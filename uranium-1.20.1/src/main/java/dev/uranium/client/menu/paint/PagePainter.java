package dev.uranium.client.menu.paint;

import dev.uranium.client.menu.layout.Frame;
import dev.uranium.client.menu.motion.Motion;
import dev.uranium.client.menu.motion.Sparks;
import dev.uranium.client.menu.state.Menu;
import dev.uranium.client.menu.text.Lettering;
import dev.uranium.client.menu.text.MenuFont;
import dev.uranium.client.menu.widget.Widget;
import java.util.List;
import org.jetbrains.annotations.Nullable;

public final class PagePainter {
   private static final int MARKS = 12;
   private static final int TITLE_MARGIN = 12;
   private static final int SMALL_TITLE = 3;
   private static final int TITLE_LETTER_PITCH = 14;
   private final MenuFont font;
   private final LogoPainter logo;
   private final WidgetPainter widgets = new WidgetPainter();
   private @Nullable String title;
   private @Nullable Lettering titleLetters;
   private double[] titleLevels = new double[0];
   private int titleRoom;
   private boolean isTitleSmall;

   public PagePainter(MenuFont font, Lettering logo) {
      this.font = font;
      this.logo = new LogoPainter(logo);
   }

   public void paint(Canvas canvas, Menu menu, @Nullable String title) {
      this.paint(canvas, menu, title, true);
   }

   public void paint(Canvas canvas, Menu menu, @Nullable String title, boolean showLogo) {
      if (menu.age() >= 0.0) {
         this.content(canvas, menu, title, showLogo);
      }

      sparks(canvas, menu.session().sparks());
   }

   private void content(Canvas canvas, Menu menu, @Nullable String title, boolean showLogo) {
      Frame frame = menu.frame();
      this.widgets.start(canvas, menu);
      if (title == null) {
         if (showLogo) {
            this.logo.paint(canvas, frame.centreX(), frame.logoY(), menu.session().time(), menu.session().hasMotion());
         }

         this.widgets(menu, true);
         tip(canvas, menu);
      } else {
         canvas.clip(frame.viewTop() - 8, menu.viewBottom() + 4);
         this.widgets(menu, false);
         canvas.unclip();
         this.title(canvas, frame, title, menu.age());
         this.widgets(menu, true);
         if (menu.maxScroll() > 0) {
            scrollMarks(canvas, frame, Math.min(1.0, menu.scroll() / menu.maxScroll()));
         }

         tip(canvas, menu);
      }
   }

   private void widgets(Menu menu, boolean fixed) {
      List<Widget> all = menu.widgets();

      for (int i = 0; i < all.size(); i++) {
         Widget widget = all.get(i);
         if (widget.isFixed() == fixed && (fixed || this.isInView(menu.frame(), widget))) {
            this.widgets.paint(widget, i);
         }
      }
   }

   private boolean isInView(Frame frame, Widget widget) {
      return widget.bottom() > frame.viewTop() - 40 && widget.y() < frame.viewBottom() + 40;
   }

   private void title(Canvas canvas, Frame frame, String title, double age) {
      if (!title.isEmpty()) {
         int room = frame.width() - 24;
         if (!title.equals(this.title) || room != this.titleRoom) {
            this.titleRoom = room;
            this.title = title;
            this.titleLetters = Lettering.title(title, this.font);
            this.titleLevels = new double[title.length()];
            this.isTitleSmall = (this.titleLetters == null ? 2 * canvas.font().of(title) : this.titleLetters.width()) > room;
         }

         if (this.isTitleSmall) {
            smallTitle(canvas, frame, title, Motion.titleLevel(age, 0));
         } else if (this.titleLetters == null) {
            double level = Motion.titleLevel(age, 0);
            canvas.largeText(title, frame.centreX(), frame.top(), 1924114, 1.0);
            canvas.largeText(title, frame.centreX(), frame.top(), 6487869, level);
            canvas.largeText(title, frame.centreX(), frame.top(), 15794152, level - 1.0);
         } else {
            int letters = this.titleLetters.count();

            for (int i = 0; i < letters; i++) {
               this.titleLevels[i] = Motion.titleLevel(age, i);
            }

            double x = frame.centreX() - this.titleLetters.width() / 2.0;
            LetteringPainter.paint(canvas, this.titleLetters, x, frame.top(), this.titleLevels);
            double runner = Motion.titleRunner(age);
            if (runner > 0.0 && runner < letters + 7) {
               double runnerX = x + runner * 14.0;
               canvas.dotGlow(runnerX, frame.top() + 5, runner < letters ? 1.0 : 0.6);
               canvas.square(runnerX, frame.top() + 5, 4, 16777215, Motion.titleRunnerAlpha(runner, letters));
            }
         }
      }
   }

   private static void smallTitle(Canvas canvas, Frame frame, String title, double level) {
      int x = frame.centreX() - (canvas.font().of(title) >> 1);
      int y = frame.top() + 3;
      canvas.textGlow(title, x, y, level);
      canvas.text(title, x, y, 1924114, 1.0);
      canvas.text(title, x, y, 6487869, level);
      canvas.text(title, x, y, 15794152, level - 1.0);
   }

   private static void scrollMarks(Canvas canvas, Frame frame, double position) {
      int current = Canvas.round(position * 11.0);

      for (int i = 0; i < 12; i++) {
         boolean here = i == current;
         canvas.square(frame.width() - 10, frame.viewTop() + i * frame.viewHeight() / 12.0 + 4.0, here ? 4 : 2, here ? 13041588 : 1919508, 1.0);
      }
   }

   private static void tip(Canvas canvas, Menu menu) {
      List<String> lines = menu.tipLines();
      int last = menu.frame().tipY() + (lines.size() > 1 ? 5 : 0);

      for (int i = 0; i < lines.size(); i++) {
         canvas.centredText(lines.get(i), menu.frame().centreX(), last - (lines.size() - 1 - i) * 10, 4950588, 1.0);
      }
   }

   private static void sparks(Canvas canvas, Sparks sparks) {
      for (int i = 0; i < sparks.count(); i++) {
         canvas.square(sparks.x(i), sparks.y(i), sparks.size(i), sparks.isWhite(i) ? 16777215 : 8257372, sparks.alpha(i));
      }
   }
}
