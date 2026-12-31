package dev.uranium.world;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunkSection;

public interface LargeShapes {
   boolean uranium$mayReachOut();

   static boolean mayReachOut(LevelChunkSection section) {
      return section instanceof LargeShapes remembered ? remembered.uranium$mayReachOut() : section.maybeHas(LargeShapes::reachesOut);
   }

   static boolean reachesOut(BlockState state) {
      return state.hasLargeCollisionShape() || state.is(Blocks.MOVING_PISTON);
   }
}
