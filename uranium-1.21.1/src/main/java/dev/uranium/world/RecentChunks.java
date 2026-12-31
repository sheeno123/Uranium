package dev.uranium.world;

import java.util.Arrays;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkAccess;

public final class RecentChunks {
   private static final int SIDE = 16;
   private final long[] positions = new long[256];
   private final ChunkAccess[] chunks = new ChunkAccess[256];
   private final boolean[] held = new boolean[256];
   private boolean empty = true;

   private static int index(long pos) {
      return ChunkPos.getX(pos) & 15 | (ChunkPos.getZ(pos) & 15) * 16;
   }

   public ChunkAccess find(long pos, boolean hold) {
      int index = index(pos);
      ChunkAccess chunk = this.chunks[index];
      return chunk != null && this.positions[index] == pos && (this.held[index] || !hold) ? chunk : null;
   }

   public void remember(long pos, ChunkAccess chunk, boolean held) {
      int index = index(pos);
      this.positions[index] = pos;
      this.chunks[index] = chunk;
      this.held[index] = held;
      this.empty = false;
   }

   public void forgetAll() {
      if (!this.empty) {
         Arrays.fill(this.chunks, null);
         this.empty = true;
      }
   }
}
