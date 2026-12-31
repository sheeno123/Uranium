package dev.uranium.client.menu.paint;

import dev.uranium.client.menu.motion.Motion;

final class Dots {
   private static final int SIZE = 4;
   private static final int BELOW_TOP = 2;
   private static final double RESTING_LIGHT = 0.55;

   private Dots() {
   }

   static void paint(Canvas canvas, int x, int y, int side, int travel, boolean focused, double light, double sinceFocus, boolean motion) {
      int top = y + 2;
      if (!focused) {
         if (motion && light > 0.04) {
            double left = x + Motion.dotLeaveOffset(light, side);
            canvas.dotGlow(left, top, light * 0.4);
            canvas.square(left, top, 4, 6487869, light * 0.8);
         }
      } else if (!motion) {
         canvas.dotGlow(x, top, 0.55);
         canvas.fill(x, top, 4, 4, 13041588);
      } else {
         double left = x + Motion.dotOffset(sinceFocus, side, travel);
         double alpha = Motion.dotAlpha(sinceFocus);
         int trail = Motion.dotTrail(sinceFocus, travel);

         for (int i = 1; i <= trail; i += 2) {
            canvas.square(left + (side > 0 ? 4 + i : -i - 1), top + 1, 2, 6487869, Motion.dotTrailAlpha(i, trail, alpha));
         }

         double flash = Motion.dotFlash(sinceFocus);
         canvas.dotGlow(left, top, (0.55 + flash * 1.1) * alpha);
         canvas.square(left, top, 4, 13041588, alpha);
         canvas.square(left, top, 4, 16777215, flash);
      }
   }
}
