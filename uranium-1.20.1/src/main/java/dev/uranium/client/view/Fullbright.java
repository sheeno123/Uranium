package dev.uranium.client.view;

import dev.uranium.Uranium;
import dev.uranium.module.UraniumMixinPlugin;
import dev.uranium.module.Choices;
import java.io.IOException;

public final class Fullbright {
   private static final String NAME = "fullbright";
   private static final Choices CHOICES = UraniumMixinPlugin.states().choices();
   private static boolean on = CHOICES.get("fullbright", false);

   private Fullbright() {
   }

   public static boolean isAvailable() {
      return UraniumMixinPlugin.states().isOn("view.fullbright");
   }

   public static boolean isOn() {
      return on && isAvailable();
   }

   public static void use(boolean on) {
      Fullbright.on = on;
   }

   public static void turn(boolean on) {
      use(on);

      try {
         CHOICES.set("fullbright", on, false);
      } catch (IOException e) {
         Uranium.LOGGER.error("Could not save the choice for fullbright", e);
      }
   }
}
