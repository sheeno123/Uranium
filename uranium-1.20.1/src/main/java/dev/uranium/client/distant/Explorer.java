package dev.uranium.client.distant;

import dev.uranium.distant.KnownLand;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.Util;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.ChunkStatus;
import org.jetbrains.annotations.Nullable;

final class Explorer {
   private static final int LOOKS_PER_FRAME = 64;
   private static final int READS_PER_FRAME = 2;
   private static final int MILLIS_BETWEEN_READS = 5000;
   private static final int MILLIS_TO_CLOSE = 50;
   private final ClientLevel level;
   private final KnownLand known;
   private final Long2LongOpenHashMap read = new Long2LongOpenHashMap();
   private int centerX;
   private int centerZ;
   private int radius;
   private int next;

   Explorer(ClientLevel level, KnownLand known) {
      this.level = level;
      this.known = known;
   }

   void update(int centerX, int centerZ, int radius) {
      this.centerX = centerX;
      this.centerZ = centerZ;
      this.radius = radius + 1;
      int wide = 2 * this.radius + 1;
      int reads = 2;
      long now = Util.getMillis();

      for (int i = 0; i < 64 && reads > 0; i++) {
         this.next = (this.next + 1) % (wide * wide);
         LevelChunk chunk = this.chunk(centerX - this.radius + this.next / wide, centerZ - this.radius + this.next % wide);
         if (chunk != null && this.isNews(chunk) && now - this.read.getOrDefault(key(chunk), now - 5000L) >= 5000L) {
            this.read(chunk, now);
            reads--;
         }
      }
   }

   private static long key(LevelChunk chunk) {
      return chunk.getPos().toLong();
   }

   private @Nullable LevelChunk chunk(int x, int z) {
      return this.level.getChunkSource().getChunk(x, z, ChunkStatus.FULL, false);
   }

   private boolean isNews(LevelChunk chunk) {
      return chunk.isUnsaved() || !this.read.containsKey(key(chunk));
   }

   private void read(LevelChunk chunk, long now) {
      chunk.setUnsaved(false);
      this.read.put(key(chunk), now);
      this.known.remember(chunk, this.level.getSeaLevel());
   }

   void leave(LevelChunk chunk) {
      if (this.isNews(chunk)) {
         this.known.remember(chunk, this.level.getSeaLevel());
      }

      this.read.remove(key(chunk));
   }

   void close() {
      long end = Util.getMillis() + 50L;

      for (int x = this.centerX - this.radius; x <= this.centerX + this.radius && Util.getMillis() < end; x++) {
         for (int z = this.centerZ - this.radius; z <= this.centerZ + this.radius && Util.getMillis() < end; z++) {
            LevelChunk chunk = this.chunk(x, z);
            if (chunk != null) {
               this.leave(chunk);
            }
         }
      }

      this.known.close();
   }
}
