package dev.uranium.distant;

import java.util.Arrays;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

final class Hollows {
   final short[] roof;
   final short[] ground;
   final short[] water;
   final @Nullable BlockState[] top;
   final @Nullable BlockState[] wet;

   Hollows(int columns) {
      this.roof = new short[columns];
      this.ground = new short[columns];
      this.water = new short[columns];
      this.top = new BlockState[columns];
      this.wet = new BlockState[columns];
      Arrays.fill(this.roof, (short)-32768);
      Arrays.fill(this.ground, (short)-32768);
      Arrays.fill(this.water, (short)-32768);
   }

   boolean has(int i) {
      return this.roof[i] != -32768;
   }

   int surface(int i) {
      return Math.max(this.ground[i], this.water[i]);
   }

   boolean isWet(int i) {
      return this.water[i] != -32768 && this.water[i] > this.ground[i];
   }

   void clear(int i) {
      this.roof[i] = -32768;
      this.ground[i] = -32768;
      this.water[i] = -32768;
      this.top[i] = null;
      this.wet[i] = null;
   }

   void set(int i, Hollows other, int j) {
      this.roof[i] = other.roof[j];
      this.ground[i] = other.ground[j];
      this.water[i] = other.water[j];
      this.top[i] = other.top[j];
      this.wet[i] = other.wet[j];
   }

   static boolean isSame(@Nullable Hollows one, int i, @Nullable Hollows other, int j) {
      boolean here = one != null && one.has(i);
      boolean there = other != null && other.has(j);
      return here && there
         ? one.roof[i] == other.roof[j]
            && one.ground[i] == other.ground[j]
            && one.water[i] == other.water[j]
            && one.top[i] == other.top[j]
            && one.wet[i] == other.wet[j]
         : here == there;
   }
}
