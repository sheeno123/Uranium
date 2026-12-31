package dev.uranium.client.distant;

import dev.uranium.Uranium;
import dev.uranium.distant.KnownLand;
import dev.uranium.distant.LandColors;
import dev.uranium.distant.LandMesher;
import dev.uranium.distant.LandPlants;
import dev.uranium.distant.LandQuads;
import dev.uranium.distant.LandSource;
import dev.uranium.distant.LandTile;
import dev.uranium.distant.LandView;
import java.lang.management.ManagementFactory;
import java.lang.management.MemoryPoolMXBean;
import java.lang.management.MemoryType;
import java.lang.management.MemoryUsage;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.LockSupport;
import net.minecraft.Util;
import net.minecraft.server.level.ServerLevel;
import org.jetbrains.annotations.Nullable;

/** Make the tiles that are wanted, the most urgent ones first. */
final class LandWorkers implements AutoCloseable {
   private static final int COLUMNS = LandTile.WIDE * LandTile.WIDE;
   private static final int WAITING = 256;
   private static final List<MemoryPoolMXBean> POOLS = ManagementFactory.getMemoryPoolMXBeans().stream().filter(pool -> pool.getType() == MemoryType.HEAP).toList();
   private final @Nullable ServerLevel seed;
   private final @Nullable LandPlants plants;
   private final KnownLand known;
   private final BlockPalette palette;
   private final Thread[] threads;
   private final Set<Long> working = ConcurrentHashMap.newKeySet();
   final ConcurrentLinkedQueue<LandWorkers.Made> made = new ConcurrentLinkedQueue<>();
   private final AtomicInteger waiting = new AtomicInteger();
   private volatile Wanted wanted = new Wanted(new long[0]);
   private volatile boolean closed;
   private volatile long slowUntil;
   private volatile int room;

   LandWorkers(@Nullable ServerLevel seed, KnownLand known, BlockPalette palette) {
      this.seed = seed;
      this.plants = seed == null ? null : new LandPlants(seed, seed.getChunkSource().getGenerator());
      this.known = known;
      this.palette = palette;
      this.threads = new Thread[Math.max(1, Runtime.getRuntime().availableProcessors() - 2)];
      this.room = this.threads.length;

      for (int i = 0; i < this.threads.length; i++) {
         int number = i;
         this.threads[i] = new Thread(() -> this.run(number), "Uranium distant land " + i);
         this.threads[i].setDaemon(true);
         this.threads[i].setPriority(Thread.MIN_PRIORITY);
         this.threads[i].start();
      }
   }

   void want(long[] keys) {
      this.wanted = new Wanted(keys);
      this.room = room(this.threads.length, kept(), Runtime.getRuntime().maxMemory());

      for (Thread thread : this.threads) {
         LockSupport.unpark(thread);
      }
   }

   /** How much memory is still in use right after Java has cleared up. In between it is nearly full most of the time, and that means nothing. */
   private static long kept() {
      long sum = 0L;

      for (MemoryPoolMXBean pool : POOLS) {
         MemoryUsage left = pool.getCollectionUsage();
         sum += left == null ? 0L : left.getUsed();
      }

      return sum;
   }

   /** With hardly any memory left, the game only clears up and stands still. Land can wait. */
   static int room(int threads, long kept, long max) {
      long percent = kept * 100L / max;
      return percent >= 90L ? 0 : percent >= 82L ? 1 : threads;
   }

   /** For a while. The world makes its own chunks on the same processor, and those are more important. */
   void slowDown() {
      this.slowUntil = Util.getMillis() + 5000L;
   }

   void taken(LandWorkers.Made made) {
      this.waiting.decrementAndGet();
      this.working.remove(made.key);
   }

   private void run(int number) {
      LandSource source = this.seed == null ? null : new LandSource(this.seed, this.plants);
      LandColors colors = this.palette.forOneThread();

      while (!this.closed) {
         Wanted wanted = this.wanted;
         boolean mayWork = number < this.room && number < Workload.limit(this.threads.length, Util.getMillis() < this.slowUntil) && this.waiting.get() < WAITING;
         int next = mayWork ? wanted.next.getAndIncrement() : Integer.MAX_VALUE;
         if (next < 0 || next >= wanted.keys.length) {
            LockSupport.parkNanos(this, TimeUnit.MILLISECONDS.toNanos(50L));
         } else if (this.working.add(wanted.keys[next])) {
            long key = wanted.keys[next];
            this.waiting.incrementAndGet();
            this.made.add(this.make(key, source, colors));
         }
      }
   }

   private LandWorkers.Made make(long key, @Nullable LandSource source, LandColors colors) {
      long version = this.known.version();

      try {
         LandTile tile = new LandTile(LandView.level(key), LandView.tileX(key), LandView.tileZ(key));
         int seen = this.known.show(tile);
         if (seen < COLUMNS && source != null) {
            tile = new LandTile(LandView.level(key), LandView.tileX(key), LandView.tileZ(key));
            source.fill(tile);
            if (seen > 0) {
               this.known.show(tile);
            }
         } else if (seen == 0) {
            return new LandWorkers.Made(key, LandQuads.none(), version);
         }

         return new LandWorkers.Made(key, LandMesher.mesh(tile, colors), version);
      } catch (RuntimeException | LinkageError | StackOverflowError e) {
         if (!this.closed) {
            Uranium.LOGGER.error("Could not make distant land at {} {}", LandView.tileX(key), LandView.tileZ(key), e);
         }

         return new LandWorkers.Made(key, LandQuads.none(), version);
      }
   }

   /** The world must not go away while somebody still asks it. */
   @Override
   public void close() {
      this.closed = true;

      for (Thread thread : this.threads) {
         LockSupport.unpark(thread);
      }

      for (Thread thread : this.threads) {
         try {
            thread.join(2000L);
         } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
         }
      }
   }

   record Made(long key, LandQuads quads, long version) {
   }

   private record Wanted(long[] keys, AtomicInteger next) {
      Wanted(long[] keys) {
         this(keys, new AtomicInteger());
      }
   }
}