package dev.uranium.mixin.world.random_ticks;

import dev.uranium.world.GrowingSections;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(LevelChunk.class)
abstract class LevelChunkMixin implements GrowingSections.Chunk {
   @Unique
   private GrowingSections uranium$growingSections;

   @Override
   public GrowingSections uranium$growingSections() {
      if (this.uranium$growingSections == null) {
         this.uranium$growingSections = new GrowingSections(((LevelChunk)(Object)this).getSections());
      }

      return this.uranium$growingSections;
   }
}
