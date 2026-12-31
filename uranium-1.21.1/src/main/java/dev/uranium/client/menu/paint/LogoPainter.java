package dev.uranium.client.menu.paint;

import dev.uranium.client.menu.motion.Motion;
import dev.uranium.client.menu.text.Lettering;

public final class LogoPainter {
   private static final int MIDDLE = 14;
   private final Lettering logo;
   private final double[] levels;
   private double loopTime;

   public LogoPainter(Lettering logo) {
      this.logo = logo;
      this.levels = new double[logo.count()];
   }

   public void paint(Canvas canvas, int centreX, int y, double time, boolean motion) {
      this.paint(canvas, centreX, y, time, motion, 1.0);
   }

   public void paint(Canvas canvas, int centreX, int y, double time, boolean motion, double opacity) {
      if (!(opacity <= 0.0)) {
         double x = centreX - this.logo.width() / 2.0;
         this.loopTime = Motion.logoTime(time);

         for (int i = 0; i < this.levels.length; i++) {
            this.levels[i] = motion ? Motion.logoLevel(this.loopTime, i) : 1.0;
         }

         LetteringPainter.paint(canvas, this.logo, x, y, this.levels, opacity);
         if (motion) {
            int middle = y + 14;
            if (this.loopTime < 0.7) {
               this.neutron(canvas, x, middle, opacity);
            }

            for (int letter = 0; letter < this.logo.count(); letter++) {
               double sinceHit = this.loopTime - Motion.logoHit(letter);
               if (sinceHit >= 0.0 && sinceHit <= 1.5) {
                  this.jump(canvas, letter, x, middle, sinceHit, opacity);
                  this.sparks(canvas, letter, x, middle, sinceHit, opacity);
               }
            }
         }
      }
   }

   private void neutron(Canvas canvas, double logoX, int middle, double opacity) {
      double x = Motion.neutronX(this.loopTime, logoX);
      double alpha = Motion.neutronAlpha(this.loopTime) * opacity;

      for (int i = 22; i > 0; i--) {
         canvas.square(x - i * 2.2, middle, 2, 6487869, Motion.neutronTailAlpha(i, this.loopTime) * opacity);
      }

      canvas.square(x, middle, 4, 16777215, alpha);
      canvas.dotGlow(x, middle, 1.3 * alpha);
   }

   private void jump(Canvas canvas, int letter, double logoX, int middle, double sinceHit, double opacity) {
      if (letter != this.logo.count() - 1 && !(sinceHit >= 0.17)) {
         int end = this.logo.left()[letter] + this.logo.widthOf(letter);
         double x = logoX + end + (this.logo.left()[letter + 1] - end) * sinceHit / 0.17;
         canvas.dotGlow(x - 2.0, middle - 2, opacity);
         canvas.square(x - 2.0, middle - 2, 3, 16777215, opacity);
      }
   }

   private void sparks(Canvas canvas, int letter, double logoX, int middle, double sinceHit, double opacity) {
      double centre = logoX + this.logo.left()[letter] + this.logo.widthOf(letter) / 2.0;
      double alpha = Motion.logoSparkAlpha(sinceHit) * opacity;
      int size = Motion.logoSparkSize(sinceHit);
      int color = Motion.logoSparkIsWhite(sinceHit) ? 16777215 : 8257372;

      for (int spark = 0; spark < Motion.logoSparks(letter); spark++) {
         double x = centre + Motion.logoSparkX(letter, spark, sinceHit);
         double y = middle + Motion.logoSparkY(letter, spark, sinceHit);
         if (Motion.logoSparkGlows(letter, spark)) {
            canvas.dotGlow(x, y, alpha * 0.8);
         }

         canvas.square(x, y, size, color, alpha);
      }
   }
}
