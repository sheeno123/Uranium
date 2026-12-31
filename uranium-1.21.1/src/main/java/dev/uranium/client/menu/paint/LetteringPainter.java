package dev.uranium.client.menu.paint;

import dev.uranium.client.menu.text.Lettering;
import dev.uranium.client.menu.text.Shape;

final class LetteringPainter {
   private static final double GLOW = 0.85;

   private LetteringPainter() {
   }

   static void paint(Canvas canvas, Lettering line, double x, int y, double[] levels) {
      paint(canvas, line, x, y, levels, 1.0);
   }

   static void paint(Canvas canvas, Lettering line, double x, int y, double[] levels, double opacity) {
      if (!(opacity <= 0.0)) {
         for (int i = 0; i < line.count(); i++) {
            Shape letter = line.letters()[i];
            if (letter != null) {
               canvas.letterGlow(letter, Canvas.round(x + line.left()[i]), y, levels[i] * 0.85 * opacity);
            }
         }

         for (int i = 0; i < line.count(); i++) {
            Shape letter = line.letters()[i];
            if (letter != null) {
               int left = Canvas.round(x + line.left()[i]);
               canvas.letter(letter, line.cell(), left, y, 1924114, opacity);
               canvas.letter(letter, line.cell(), left, y, 6487869, levels[i] * opacity);
               canvas.letter(letter, line.cell(), left, y, 15794152, (levels[i] - 1.0) * opacity);
            }
         }
      }
   }
}
