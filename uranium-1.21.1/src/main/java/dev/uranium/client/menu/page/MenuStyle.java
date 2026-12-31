package dev.uranium.client.menu.page;

import dev.uranium.Uranium;
import dev.uranium.module.UraniumMixinPlugin;
import dev.uranium.module.ModuleStates;
import java.io.IOException;

public final class MenuStyle {
   private static final ModuleStates STATES = UraniumMixinPlugin.states();
   private static boolean uranium = isLoaded() && STATES.menus().isUranium();

   private MenuStyle() {
   }

   private static boolean isLoaded() {
      return STATES.isOn("menus.replace_vanilla_screens");
   }

   public static boolean isUranium() {
      return uranium;
   }

   public static boolean isUraniumChosen() {
      return STATES.menus().isUranium() && (uranium || canBeUranium());
   }

   public static boolean canBeUranium() {
      return isLoaded() || STATES.isOnByItself("menus.replace_vanilla_screens") || STATES.next("menus.replace_vanilla_screens").on();
   }

   public static boolean needsRestart() {
      return !isLoaded() && STATES.menus().isUranium() && canBeUranium();
   }

   public static void choose(boolean wanted) {
      uranium = wanted && isLoaded();

      try {
         STATES.menus().choose(wanted);
      } catch (IOException e) {
         Uranium.LOGGER.error("Could not save the choice for the menus", e);
      }
   }
}
