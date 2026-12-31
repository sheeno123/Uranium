package dev.uranium.client.menu.data;

import dev.uranium.client.menu.motion.Motion;

public final class Loading {
   private static final double SPEED = 9.0;
   private double real;
   private double shown;

   public void reach(double fraction) {
      this.real = Math.max(this.real, Motion.clamp01(fraction));
   }

   public void advance(double seconds, boolean motion) {
      this.shown = motion && this.real < 1.0 ? this.real + (this.shown - this.real) * Math.exp(-9.0 * seconds) : this.real;
   }

   public double shown() {
      return this.shown;
   }

   public boolean isDone() {
      return this.real >= 1.0;
   }
}
