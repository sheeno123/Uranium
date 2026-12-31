package dev.uranium.client.view;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

public final class Zoom {
   public static final KeyMapping KEY = new KeyMapping("key.uranium.zoom", GLFW.GLFW_KEY_C, KeyMapping.CATEGORY_MISC);
   private static final double LONGEST_FRAME = 0.1;
   private static final Lens LENS = new Lens();
   private static long last;

   private Zoom() {
   }

   public static double angle(double degrees) {
      long now = System.nanoTime();
      LENS.pass(Math.min((now - last) / 1.0E9, LONGEST_FRAME), isHeld());
      last = now;
      return LENS.angle((float)degrees);
   }

   public static double handAngle(double degrees) {
      return LENS.angle((float)degrees);
   }

   public static boolean isHeldWith(KeyMapping other) {
      return KEY.same(other) && isHeld();
   }

   private static boolean isHeld() {
      Minecraft minecraft = Minecraft.getInstance();
      return KEY.isDown() && minecraft.player != null && minecraft.screen == null && minecraft.getOverlay() == null;
   }

   public static double times() {
      return LENS.times();
   }

   public static boolean scroll(double notches) {
      if (!isHeld()) {
         return false;
      }

      LENS.turn(notches);
      return true;
   }
}
