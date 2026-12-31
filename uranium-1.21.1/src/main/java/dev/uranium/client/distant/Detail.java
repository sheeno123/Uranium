package dev.uranium.client.distant;

import net.minecraft.util.Mth;
import dev.uranium.Uranium;
import dev.uranium.module.UraniumMixinPlugin;
import dev.uranium.module.Choices;
import java.io.IOException;

public final class Detail {
   private static final int USUAL = 5;
   private static final int[] STEPS = new int[]{8, 5, 3, 2, 1};
   private static final String NAME = "distant.pixels";
   private static final Choices CHOICES = UraniumMixinPlugin.states().choices();
   private static int pixels = Mth.clamp(CHOICES.number("distant.pixels", Integer.getInteger("uranium.distant.pixels", USUAL)), 1, 32);

   private Detail() {
   }

   static double most() {
      return pixels;
   }

   public static int steps() {
      return STEPS.length;
   }

   public static int step() {
      int best = 0;

      for (int i = 1; i < STEPS.length; i++) {
         if (Math.abs(STEPS[i] - pixels) < Math.abs(STEPS[best] - pixels)) {
            best = i;
         }
      }

      return best;
   }

   public static void choose(int step) {
      if (pixels != STEPS[step]) {
         pixels = STEPS[step];
         DistantLand.detailChanged();

         try {
            CHOICES.setNumber("distant.pixels", pixels);
         } catch (IOException e) {
            Uranium.LOGGER.error("Could not save the detail of distant land", e);
         }
      }
   }
}
