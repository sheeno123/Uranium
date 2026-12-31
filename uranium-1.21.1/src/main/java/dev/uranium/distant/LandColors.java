package dev.uranium.distant;

import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;

public interface LandColors {
   /** Shader packs light leaves in their own way. */
   int PAINTED = 32768;

   /** Before the colors of a tile are asked for. */
   default void start(LandTile tile) {
   }

   int top(BlockState var1, Holder<Biome> var2, int var3, int var4);

   int side(BlockState var1, Holder<Biome> var2, int var3, int var4);

   int water(BlockState var1, Holder<Biome> var2, int var3, int var4, int var5, int var6);

   int below(int var1, int var2);

   int mix(int var1, int var2, float var3);

   static int pack(int red, int green, int blue) {
      return Math.min(31, (red * 31 + 127) / 255) << 10 | Math.min(31, (green * 31 + 127) / 255) << 5 | Math.min(31, (blue * 31 + 127) / 255);
   }
}
