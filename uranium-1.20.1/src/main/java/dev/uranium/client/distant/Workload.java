package dev.uranium.client.distant;

import net.minecraft.util.Mth;
import dev.uranium.Uranium;
import dev.uranium.module.UraniumMixinPlugin;
import dev.uranium.module.Choices;
import java.io.IOException;

public final class Workload {
   private static final int USUAL = 100;
   private static final int[] STEPS = new int[]{25, 50, 75, 100};
   private static final String NAME = "distant.processor";
   private static final Choices CHOICES = UraniumMixinPlugin.states().choices();
   private static int percent = Mth.clamp(CHOICES.number("distant.processor", 100), 1, 100);

   private Workload() {
   }

   static int limit(int threads, boolean slow) {
      return Math.max(1, threads * (slow ? Math.min(percent, STEPS[0]) : percent) / 100);
   }

   public static int percent() {
      return percent;
   }

   public static int steps() {
      return STEPS.length;
   }

   public static int step() {
      int best = 0;

      for (int i = 1; i < STEPS.length; i++) {
         if (Math.abs(STEPS[i] - percent) < Math.abs(STEPS[best] - percent)) {
            best = i;
         }
      }

      return best;
   }

   public static void choose(int step) {
      if (percent != STEPS[step]) {
         percent = STEPS[step];

         try {
            CHOICES.setNumber("distant.processor", percent);
         } catch (IOException e) {
            Uranium.LOGGER.error("Could not save how much of the processor distant land may use", e);
         }
      }
   }
}
