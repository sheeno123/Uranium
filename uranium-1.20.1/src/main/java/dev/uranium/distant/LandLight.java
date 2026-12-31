package dev.uranium.distant;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public final class LandLight {
   static final int OPEN = 0;
   static final int DEEP = 4;
   private static final int STRONG = 12;
   private static final int[] SKY = new int[]{
      15, 14, 13, 12, 11, 10, 9, 8, 4, 15, 4, 15, 15, 15, 15, 15, 15, 15, 15, 15, 12, 12, 11, 10, 9, 9, 9, 8, 4, 4, 4, 4
   };
   private static final int[] BLOCK = new int[]{0, 0, 0, 0, 0, 0, 0, 0, 0, 15, 15, 3, 5, 6, 7, 8, 9, 10, 11, 12, 4, 7, 13, 11, 3, 6, 10, 9, 2, 5, 8, 13};
   private static final byte[] NEAREST = new byte[256];
   static final int GLOWS = 9;
   static final int DARK = code(4, 0);
   static final int SHADE = code(14, 0);

   private LandLight() {
   }

   static int code(int sky, int block) {
      return NEAREST[sky << 4 | block];
   }

   public static int sky(int code) {
      return SKY[code];
   }

   public static int block(int code) {
      return BLOCK[code];
   }

   static boolean glows(@Nullable BlockState block) {
      return block != null && (block.emissiveRendering(EmptyBlockGetter.INSTANCE, BlockPos.ZERO) || block.getLightEmission() >= 12);
   }

   private static float bright(int sky, int block, float day) {
      float color = Math.min(1.0F, 0.04F + day * curve(sky) + 1.4F * curve(block));
      float dark = 1.0F - color;
      return (color + 1.0F - dark * dark * dark * dark) / 2.0F;
   }

   private static float curve(int light) {
      return light / (60.0F - 3.0F * light);
   }

   static {
      for (int i = 0; i < NEAREST.length; i++) {
         float least = Float.MAX_VALUE;

         for (int code = 0; code < SKY.length; code++) {
            float day = Math.abs(bright(i >> 4, i & 15, 1.0F) - bright(SKY[code], BLOCK[code], 1.0F));
            float night = Math.abs(bright(i >> 4, i & 15, 0.2F) - bright(SKY[code], BLOCK[code], 0.2F));
            float wrong = Math.max(day, night) + ((i & 15) == 0 && BLOCK[code] > 0 ? 1.0F : 0.0F);
            if (wrong < least) {
               least = wrong;
               NEAREST[i] = (byte)code;
            }
         }
      }
   }
}
