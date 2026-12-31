package dev.uranium.loader;

import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkAccess;

public final class ChunkEvent {
   private ChunkEvent() {
   }

   public record Unload(Level getLevel, ChunkAccess getChunk) {
   }
}
