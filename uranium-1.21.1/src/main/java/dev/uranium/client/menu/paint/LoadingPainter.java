package dev.uranium.client.menu.paint;

import dev.uranium.client.menu.motion.Motion;
import dev.uranium.client.menu.widget.LoadingView;

final class LoadingPainter {
   private static final int CHUNKS = 15;
   private static final int CHUNK = 5;
   private static final int CHUNK_PITCH = 7;
   private static final int LINKS = 26;
   private static final int LINK = 4;
   private static final int LINK_PITCH = 6;
   private int shownPercent = -1;
   private String percent = "";

   void paint(Canvas canvas, LoadingView view, int centreX, double time, boolean motion) {
      LoadingView.Progress progress = view.progress();
      double fraction = Motion.clamp01(progress.fraction());
      canvas.centredText(view.shownLabel(), centreX, view.y(), 13041588, 1.0);
      int textY = view.y() + (view.isWorld() ? 132 : 54);
      if (view.isWorld()) {
         chunks(canvas, centreX, view.y() + 17, fraction, motion);
      } else {
         chain(canvas, centreX - 78, view.y() + 34, fraction, progress.isDone(), time, motion);
      }

      canvas.centredText(this.percent(fraction), centreX, textY, 6487869, 1.0);
      canvas.centredText(progress.status(), centreX, textY + 13, progress.isDone() ? 13041588 : 6929748, 1.0);
   }

   private String percent(double fraction) {
      int now = Canvas.round(fraction * 100.0);
      if (now != this.shownPercent) {
         this.shownPercent = now;
         this.percent = now + "%";
      }

      return this.percent;
   }

   private static void chunks(Canvas canvas, int centreX, int top, double fraction, boolean motion) {
      int left = centreX - 52;
      canvas.aura(centreX - 10, top + 18, 0.5 * fraction);

      for (int j = 0; j < 15; j++) {
         for (int i = 0; i < 15; i++) {
            int x = left + i * 7;
            int y = top + j * 7;
            canvas.fill(x, y, 5, 5, 861194);
            double lit = Motion.chunkCell(fraction, i, j);
            if (!(lit <= 0.0)) {
               canvas.fill(x, y, 5, 5, Motion.chunkCellIsDark(i, j) ? 3115551 : 4178981);
               double flash = motion ? Math.exp(-lit * 16.0) : 0.0;
               if (flash > 0.03) {
                  canvas.fill(x, y, 5, 5, 15794152, flash);
                  if (flash > 0.4) {
                     canvas.boxGlow(x, y, 5, 5, flash * 0.7);
                  }
               }
            }
         }
      }

      int middle = 49;
      canvas.fill(left + middle, top + middle, 5, 5, 16777215);
   }

   private static void chain(Canvas canvas, int left, int y, double fraction, boolean done, double time, boolean motion) {
      int lit = (int)Math.floor(fraction * 26.0);
      canvas.boxGlow(left, y, lit * 6 - 2, 4, 0.6);

      for (int i = 0; i < 26; i++) {
         canvas.fill(left + i * 6, y, 4, 4, i == lit - 1 ? 16777215 : (i < lit ? 6487869 : 1919508));
      }

      if (motion && !done) {
         double x = left + Motion.mod(time * 1.3, 1.0) * fraction * 26.0 * 6.0;
         canvas.dotGlow(x - 2.0, y, 1.0);
         canvas.square(x, y, 4, 16777215, 1.0);
      }
   }
}
