package dev.uranium.client.menu.page;

import dev.uranium.Uranium;
import dev.uranium.module.UraniumMixinPlugin;
import dev.uranium.module.Choices;
import java.io.IOException;

public final class MenuSettings {
   private static final String ANIMATION = "menus.animation";
   private static final Choices CHOICES = UraniumMixinPlugin.states().choices();
   private static boolean animation = CHOICES.get("menus.animation", true);

   private MenuSettings() {
   }

   public static boolean hasAnimation() {
      return animation;
   }

   public static void setAnimation(boolean on) {
      animation = on;

      try {
         CHOICES.set("menus.animation", on, true);
      } catch (IOException e) {
         Uranium.LOGGER.warn("Could not save the setting for the menu animation", e);
      }
   }
}
