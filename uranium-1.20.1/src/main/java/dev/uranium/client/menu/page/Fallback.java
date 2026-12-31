package dev.uranium.client.menu.page;

import dev.uranium.Uranium;
import net.minecraft.client.Minecraft;

public final class Fallback {
   private static boolean active;

   private Fallback() {
   }

   public static boolean isActive() {
      return active;
   }

   static void start(String what, Throwable problem) {
      if (!active) {
         active = true;
         Uranium.LOGGER.error("{} failed. Minecraft's own menus are used until the game is started again", what, problem);
      }
   }

   static void leave(Page page, Throwable problem) {
      start(page.getClass().getName(), problem);
      Minecraft minecraft = Minecraft.getInstance();
      minecraft.tell(() -> {
         if (Page.in(minecraft.screen) == page) {
            minecraft.setScreen(page.vanilla());
         }
      });
   }
}
