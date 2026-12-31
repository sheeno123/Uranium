package dev.uranium.distant;

import dev.uranium.Uranium;
import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.channels.OverlappingFileLockException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.LockSupport;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.FileUtil;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.storage.RegionFileStorage;
import net.minecraft.world.level.chunk.storage.RegionStorageInfo;
import javax.annotation.Nullable;

public final class KnownLand implements AutoCloseable {
   private static final int LEVELS = 11;
   private static final int SIZE = 32;
   private static final int IN_MEMORY = 512;
   private static final long MILLIS_BETWEEN_SAVES = 10000L;
   private static final int ENOUGH_TO_DECIDE = 9;
   private static final Map<Path, Thread> WRITING = new ConcurrentHashMap<>();
   private final Path folder;
   private @Nullable RegionFileStorage[] files;
   private final HolderGetter<Biome> biomes;
   private final Long2ObjectLinkedOpenHashMap<Surface> squares = new Long2ObjectLinkedOpenHashMap();
   private final LongOpenHashSet unsaved = new LongOpenHashSet();
   private final ConcurrentLinkedQueue<KnownLand.Seen> seen = new ConcurrentLinkedQueue<>();
   private final Map<Long, Long> changed = new ConcurrentHashMap<>();
   private final AtomicLong version = new AtomicLong();
   private final Thread thread;
   private volatile boolean closed;
   private volatile long decided;
   private boolean broken;
   private @Nullable Thread before;
   private @Nullable FileChannel lock;
   private Path opened;
   private boolean asked;
   private boolean taken;

   public KnownLand(Path folder, boolean several, HolderGetter<Biome> biomes) {
      this.biomes = biomes;
      this.folder = folder;
      if (!several) {
         this.files = this.open(folder);
      }

      this.thread = new Thread(this::run, "Uranium explored land");
      this.thread.setDaemon(true);
      this.thread.setPriority(1);
      this.before = WRITING.put(folder, this.thread);
      this.thread.start();
   }

   private RegionFileStorage[] open(Path folder) {
      this.opened = folder;
      RegionFileStorage[] files = new RegionFileStorage[11];

      for (int level = 0; level < 11; level++) {
         files[level] = new RegionFileStorage(new RegionStorageInfo("uranium", Level.OVERWORLD, "land"), folder.resolve(Integer.toString(level)), false);
      }

      return files;
   }

   private synchronized void decide(List<KnownLand.Seen> first) {
      this.waitForOthers();
      String start = first.get(first.size() - 1).start;
      int chosen = -1;

      int number;
      for (number = 0; Files.isDirectory(this.folder.resolve(Integer.toString(number))); number++) {
         this.files = this.open(this.folder.resolve(Integer.toString(number)));
         int known = 0;
         int same = 0;

         for (KnownLand.Seen seen : first) {
            Surface square = this.square(0, Math.floorDiv(seen.chunkX, 2), Math.floorDiv(seen.chunkZ, 2), false);

            for (int i = 0; square != null && i < 256; i++) {
               int there = square.index((seen.chunkX & 1) * 16 + (i >> 4), (seen.chunkZ & 1) * 16 + (i & 15));
               if (square.isKnown(there) && (square.ground[there] != -32768 || seen.surface.ground[i] != -32768)) {
                  known++;
                  same += Math.abs(square.ground[there] - seen.surface.ground[i]) <= 2 ? 1 : 0;
               }
            }
         }

         this.squares.clear();
         this.closeFiles();
         if (known >= 256 && same > known / 2) {
            chosen = number;
            break;
         }

         if (known < 256 && chosen < 0 && this.isStart(number, start)) {
            chosen = number;
         }
      }

      Path folder = this.folder.resolve(Integer.toString(chosen < 0 ? number : chosen));
      this.files = this.open(folder);
      this.decided = this.version.incrementAndGet();

      try {
         Files.createDirectories(folder);
         Files.writeString(folder.resolve("start"), start);
      } catch (IOException e) {
         this.complain(e);
      }
   }

   private boolean isStart(int number, String start) {
      Path file = this.folder.resolve(Integer.toString(number)).resolve("start");

      try {
         return !Files.exists(file) || Files.readString(file).equals(start);
      } catch (IOException e) {
         this.complain(e);
         return false;
      }
   }

   private static String start(ChunkAccess chunk) {
      if (chunk instanceof LevelChunk real) {
         return real.getLevel().dimension().location() + " " + real.getLevel().getSharedSpawnPos().toShortString();
      } else {
         return "";
      }
   }

   private void closeFiles() {
      for (RegionFileStorage file : this.files) {
         try {
            file.close();
         } catch (IOException e) {
            this.complain(e);
         }
      }
   }

   public void remember(ChunkAccess chunk, int sea) {
      if (!this.closed) {
         this.seen.add(new KnownLand.Seen(chunk.getPos().x, chunk.getPos().z, SurfaceReader.read(chunk, sea), start(chunk)));
         LockSupport.unpark(this.thread);
      }
   }

   public long version() {
      return this.version.get();
   }

   public long changedAt(long key) {
      return Math.max(this.decided, this.changed.getOrDefault(key, 0L));
   }

   private void run() {
      try {
         this.work();
      } finally {
         WRITING.remove(this.folder, Thread.currentThread());
      }
   }

   private void work() {
      long lastSave = System.currentTimeMillis();
      List<KnownLand.Seen> first = new ArrayList<>();

      while (true) {
         KnownLand.Seen next = this.seen.poll();
         if (this.files == null && (next != null || !first.isEmpty())) {
            if (next != null) {
               first.add(next);
            }

            if (first.size() >= 9 || this.closed) {
               this.decide(first);
               first.forEach(this::add);
            }
         } else if (next != null) {
            this.add(next);
         } else if (this.closed) {
            this.save();
            synchronized (this) {
               if (this.files != null) {
                  this.closeFiles();
                  this.files = null;
               }

               this.unlock();
               return;
            }
         }

         long now = System.currentTimeMillis();
         if (now - lastSave > 10000L) {
            lastSave = now;
            this.save();
         }

         if (next == null && !this.closed) {
            LockSupport.parkNanos(this, TimeUnit.MILLISECONDS.toNanos(10000L));
            if (Thread.currentThread().isInterrupted()) {
               return;
            }
         }
      }
   }

   private synchronized void add(KnownLand.Seen seen) {
      int columnX = seen.chunkX * 16;
      int columnZ = seen.chunkZ * 16;
      int width = 16;
      Surface fine = this.square(0, Math.floorDiv(columnX, 32), Math.floorDiv(columnZ, 32), true);
      if (fine.put(seen.surface, Math.floorMod(columnX, 32), Math.floorMod(columnZ, 32))) {
         long version = this.version.incrementAndGet();
         this.changed(0, columnX, columnZ, width, version);

         for (int level = 1; level < 11; level++) {
            columnX >>= 1;
            columnZ >>= 1;
            width = Math.max(1, width / 2);
            Surface square = this.square(level, Math.floorDiv(columnX, 32), Math.floorDiv(columnZ, 32), true);
            boolean different = false;

            for (int x = columnX; x < columnX + width; x++) {
               for (int z = columnZ; z < columnZ + width; z++) {
                  different |= square.shrink(level, Math.floorMod(x, 32), Math.floorMod(z, 32), fine, Math.floorMod(2 * x, 32), Math.floorMod(2 * z, 32));
               }
            }

            if (!different) {
               return;
            }

            this.changed(level, columnX, columnZ, width, version);
            fine = square;
         }
      }
   }

   private void changed(int level, int columnX, int columnZ, int width, long version) {
      this.unsaved.add(LandView.key(level, Math.floorDiv(columnX, 32), Math.floorDiv(columnZ, 32)));

      for (int x = Math.floorDiv(columnX - 1, 32); x <= Math.floorDiv(columnX + width, 32); x++) {
         for (int z = Math.floorDiv(columnZ - 1, 32); z <= Math.floorDiv(columnZ + width, 32); z++) {
            this.changed.put(LandView.key(level, x, z), version);
         }
      }
   }

   public synchronized int show(LandTile tile) {
      if (tile.level < 11 && this.files != null) {
         int known = 0;
         int fromX = (tile.x >> tile.level) - 1;
         int fromZ = (tile.z >> tile.level) - 1;

         for (int squareX = Math.floorDiv(fromX, 32); squareX <= Math.floorDiv(fromX + 34 - 1, 32); squareX++) {
            for (int squareZ = Math.floorDiv(fromZ, 32); squareZ <= Math.floorDiv(fromZ + 34 - 1, 32); squareZ++) {
               Surface square = this.square(tile.level, squareX, squareZ, false);
               if (square != null) {
                  for (int x = Math.max(fromX, squareX * 32); x < Math.min(fromX + 34, (squareX + 1) * 32); x++) {
                     for (int z = Math.max(fromZ, squareZ * 32); z < Math.min(fromZ + 34, (squareZ + 1) * 32); z++) {
                        int from = square.index(x - squareX * 32, z - squareZ * 32);
                        if (square.isKnown(from)) {
                           known++;
                           square.show(from, tile, (x - fromX) * 34 + z - fromZ);
                        }
                     }
                  }
               }
            }
         }

         tile.closeCaves();
         return known;
      } else {
         return 0;
      }
   }

   public synchronized String explain(int x, int z) {
      Surface square = this.files == null ? null : this.square(0, Math.floorDiv(x, 32), Math.floorDiv(z, 32), false);
      int i = square == null ? 0 : square.index(Math.floorMod(x, 32), Math.floorMod(z, 32));
      return square != null && square.isKnown(i)
         ? "seen with ground "
            + square.ground[i]
            + " of "
            + square.top[i]
            + ", water "
            + square.water[i]
            + " of "
            + square.wet[i]
            + ", crown "
            + square.crown[i]
            + (square.hollows != null && square.hollows.has(i) ? ", air below " + square.hollows.roof[i] + " down to " + square.hollows.surface(i) : "")
         : "never seen";
   }

   private @Nullable Surface square(int level, int x, int z, boolean create) {
      long key = LandView.key(level, x, z);
      Surface square = (Surface)this.squares.getAndMoveToFirst(key);
      if (square != null) {
         return square;
      }

      this.waitForOthers();
      this.lock();
      if (this.taken) {
         this.openAgain();
      }

      try {
         CompoundTag tag = this.files[level].read(new ChunkPos(x, z));
         square = tag == null ? null : SurfaceFile.read(tag, 32, this.biomes);
      } catch (IOException | RuntimeException | OutOfMemoryError e) {
         this.complain(e);
      }

      if (square == null && create) {
         square = new Surface(32);
      }

      if (square != null) {
         this.squares.putAndMoveToFirst(key, square);

         while (this.squares.size() > 512) {
            long last = this.squares.lastLongKey();
            this.save(last);
            if (this.unsaved.contains(last) && this.squares.size() <= 1024) {
               break;
            }

            this.unsaved.remove(last);
            this.squares.removeLast();
         }
      }

      return square;
   }

   private synchronized void save() {
      LongIterator keys = new LongOpenHashSet(this.unsaved).iterator();

      while (keys.hasNext()) {
         this.save(keys.nextLong());
      }
   }

   private void save(long key) {
      Surface square = (Surface)this.squares.get(key);
      if (this.unsaved.remove(key) && square != null && !this.taken) {
         try {
            this.files[LandView.level(key)].write(new ChunkPos(LandView.tileX(key), LandView.tileZ(key)), SurfaceFile.write(square));
         } catch (IOException e) {
            this.unsaved.add(key);
            this.complain(e);
         } catch (RuntimeException e) {
            this.complain(e);
         }
      }
   }

   private void waitForOthers() {
      Thread before = this.before;
      if (before != null) {
         this.before = null;

         try {
            before.join();
         } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
         }
      }
   }

   private void lock() {
      if (!this.asked) {
         this.asked = true;

         try {
            FileUtil.createDirectoriesSafe(this.folder);
            this.lock = FileChannel.open(this.folder.resolve("in-use"), StandardOpenOption.CREATE, StandardOpenOption.WRITE);
            this.taken = this.lock.tryLock() == null;
         } catch (OverlappingFileLockException e) {
            this.taken = true;
         } catch (IOException e) {
            this.complain(e);
         }

         if (this.taken) {
            Uranium.LOGGER.warn("Another game uses the explored land in {}. This one does not save any", this.folder);
         }
      }
   }

   private void openAgain() {
      this.closeFiles();
      this.files = this.open(this.opened);
   }

   private void unlock() {
      if (this.lock != null) {
         try {
            this.lock.close();
         } catch (IOException e) {
            this.complain(e);
         }
      }
   }

   private void complain(Throwable e) {
      if (!this.broken) {
         this.broken = true;
         Uranium.LOGGER.error("Could not read or write explored land", e);
      }
   }

   @Override
   public void close() {
      this.closed = true;
      LockSupport.unpark(this.thread);
   }

   void awaitClosed() throws InterruptedException {
      this.thread.join();
   }

   private record Seen(int chunkX, int chunkZ, Surface surface, String start) {
   }
}
