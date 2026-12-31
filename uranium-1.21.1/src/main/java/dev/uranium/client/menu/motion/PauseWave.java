package dev.uranium.client.menu.motion;

public final class PauseWave {
   public static final double DARKENING = 1.0;
   public static final double LIGHTING = 0.35;
   public static final double MENU_DELAY = 0.16;
   private static final double PASSED = 0.35;
   private boolean dark;
   private boolean sweeping;
   private boolean back;
   private boolean first;
   private double time;

   public void darken(boolean animated) {
      this.turn(true, animated, 0.35);
   }

   public void light(boolean animated) {
      this.turn(false, animated, 0.35);
   }

   private void turn(boolean dark, boolean animated, double noReturn) {
      if (this.dark == dark) {
         if (!animated) {
            this.sweeping = false;
            this.back = false;
         }
      } else {
         this.dark = dark;
         if (!animated) {
            this.sweeping = false;
            this.back = false;
         } else if (this.sweeping && (this.back || this.time < noReturn)) {
            this.back = !this.back;
         } else {
            this.sweeping = true;
            this.back = false;
            this.time = 0.0;
            this.first = true;
         }
      }
   }

   public void advance(double seconds) {
      if (this.sweeping) {
         if (this.first) {
            this.first = false;
         } else {
            this.time = this.time + (this.back ? -seconds : seconds);
            if (this.back ? this.time <= 0.0 : this.time >= (this.dark ? 1.0 : 0.35)) {
               this.sweeping = false;
               this.back = false;
            }
         }
      }
   }

   public boolean isDark() {
      return this.dark;
   }

   public boolean isSweeping() {
      return this.sweeping;
   }

   public boolean isDarkeningWave() {
      return this.dark != this.back;
   }

   public double time() {
      return this.time;
   }
}
