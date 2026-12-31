package dev.uranium.client.menu.paint;

import dev.uranium.client.menu.motion.Motion;
import dev.uranium.client.menu.state.Menu;
import dev.uranium.client.menu.widget.Choice;
import dev.uranium.client.menu.widget.ConfirmText;
import dev.uranium.client.menu.widget.Cycle;
import dev.uranium.client.menu.widget.Fact;
import dev.uranium.client.menu.widget.FigureView;
import dev.uranium.client.menu.widget.Fold;
import dev.uranium.client.menu.widget.Heading;
import dev.uranium.client.menu.widget.KeyBind;
import dev.uranium.client.menu.widget.Link;
import dev.uranium.client.menu.widget.ListEntry;
import dev.uranium.client.menu.widget.LoadingView;
import dev.uranium.client.menu.widget.MenuItem;
import dev.uranium.client.menu.widget.MessageText;
import dev.uranium.client.menu.widget.PackEntry;
import dev.uranium.client.menu.widget.Picture;
import dev.uranium.client.menu.widget.PlusRow;
import dev.uranium.client.menu.widget.Slider;
import dev.uranium.client.menu.widget.TextField;
import dev.uranium.client.menu.widget.Toggle;
import dev.uranium.client.menu.widget.WardrobeEntry;
import dev.uranium.client.menu.widget.Widget;
import dev.uranium.client.menu.widget.WorldPicture;

final class WidgetPainter {
   private static final double DARK = 0.25;
   private static final int ROW_DOT = 11;
   private static final int ITEM_DOT_LEFT = 14;
   private static final int ITEM_DOT_RIGHT = 10;
   private static final int CELL_HEIGHT = 3;
   private static final int CELL_GAP = 2;
   private static final int BAR_Y = 12;
   private static final int BOX = 6;
   private final LoadingPainter loading = new LoadingPainter();
   private final FigurePainter figure = new FigurePainter();
   private Canvas canvas;
   private Menu menu;
   private boolean motion;
   private double time;
   private boolean focused;
   private double light;
   private double change;
   private double ignition;
   private double alpha;
   private double heat;

   void start(Canvas canvas, Menu menu) {
      this.canvas = canvas;
      this.menu = menu;
      this.motion = menu.session().hasMotion();
      this.time = menu.session().time();
   }

   void paint(Widget widget, int index) {
      this.focused = widget == this.menu.focused();
      this.light = widget.light();
      this.change = this.motion ? widget.sinceChange() : 9.0;
      this.ignition = Motion.ignition(this.menu.age(), index, this.menu.widgets().size());
      this.alpha = this.ignition < 0.0 ? 0.25 : 1.0;
      this.heat = Motion.heat(this.ignition, this.focused, this.menu.sinceFocus(), this.change);
      if (widget instanceof MenuItem item) {
         this.item(item);
      } else if (widget instanceof Heading heading) {
         this.heading(heading);
      } else if (widget instanceof Fact fact) {
         this.fact(fact);
      } else if (widget instanceof Slider slider) {
         this.slider(slider);
      } else if (widget instanceof Toggle toggle) {
         this.toggle(toggle);
      } else if (widget instanceof Cycle cycle) {
         this.cycle(cycle);
      } else if (widget instanceof Link link) {
         this.link(link);
      } else if (widget instanceof PlusRow plus) {
         this.plus(plus);
      } else if (widget instanceof Fold fold) {
         this.fold(fold);
      } else if (widget instanceof Choice choice) {
         this.choice(choice);
      } else if (widget instanceof KeyBind key) {
         this.key(key);
      } else if (widget instanceof TextField field) {
         this.field(field);
      } else if (widget instanceof ListEntry entry) {
         this.entry(entry, index);
      } else if (widget instanceof PackEntry pack) {
         this.pack(pack);
      } else if (widget instanceof WardrobeEntry wardrobe) {
         this.wardrobe(wardrobe);
      } else if (widget instanceof WorldPicture picture) {
         this.world(picture);
      } else if (widget instanceof ConfirmText confirm) {
         this.confirm(confirm);
      } else if (widget instanceof MessageText message) {
         this.message(message);
      } else if (widget instanceof LoadingView view) {
         this.loading.paint(this.canvas, view, this.menu.frame().centreX(), this.time, this.motion);
      } else if (widget instanceof FigureView view) {
         this.figure.paint(this.canvas, view, this.time, this.motion);
      } else {
         throw new IllegalStateException();
      }
   }

   private void dot(int x, int y, int side, int travel) {
      Dots.paint(this.canvas, x, y, side, travel, this.focused, this.light, this.menu.sinceFocus(), this.motion);
   }

   private void rowDot(Widget widget) {
      this.dot(widget.x() - 11, widget.y(), -1, widget.dotTravel());
   }

   private void label(Widget widget) {
      if (this.light > 0.02) {
         this.canvas.textGlow(widget.shownLabel(), widget.x(), widget.y(), this.light * 0.9);
      }

      this.litText(widget.shownLabel(), widget.x(), widget.y(), 6929748, this.alpha);
   }

   private void litText(String text, int x, int y, int rgb, double alpha) {
      this.canvas.text(text, x, y, rgb, alpha);
      this.canvas.text(text, x, y, 13041588, this.light);
      this.canvas.text(text, x, y, 16777215, this.heat);
   }

   private void valueAtTheRight(Widget widget, int rgb, double alpha) {
      this.canvas.text(widget.shownValue(), widget.right() - widget.shownValueWidth(), widget.y(), rgb, alpha);
   }

   private void sign(String sign, int width, Widget widget, int lower, int rgb, double alpha) {
      this.canvas.text(sign, widget.right() - width, widget.y() + lower, rgb, alpha);
   }

   private void arrow(Widget widget, int lower, int rgb) {
      this.sign(">", 4, widget, lower, rgb, this.alpha);
   }

   private int brightIfFocused() {
      return this.focused ? 13041588 : 6487869;
   }

   private void box(int x, int y, boolean on, double glow, double flash, double alpha) {
      if (on) {
         this.canvas.boxGlow(x, y, 6, 6, glow * alpha);
         this.canvas.fill(x, y, 6, 6, 6487869, alpha);
         this.canvas.fill(x, y, 6, 6, 16777215, flash);
      } else {
         this.canvas.frame(x, y, 6, 6, this.light > 0.5 ? 6929748 : 4950588, alpha);
      }
   }

   private static int cellStart(int cell, int cells, int width) {
      return Canvas.round((double)(cell * (width + 2)) / cells);
   }

   private void item(MenuItem item) {
      if (!item.isUsable()) {
         this.canvas.text(item.shownLabel(), item.x(), item.y(), 4950588, this.alpha);
      } else {
         this.label(item);
         this.dot(item.x() - 14, item.y(), -1, item.dotTravel());
         this.dot(item.right() + 10, item.y(), 1, item.dotTravel());
      }
   }

   private void heading(Heading heading) {
      this.canvas.text(heading.shownLabel(), heading.x(), heading.y(), 6487869, this.alpha);
      int textEnd = this.canvas.font().of(heading.shownLabel()) + 6;
      this.canvas.fill(heading.x() + textEnd, heading.y() + 4, heading.width() - textEnd, 1, 1919508);
   }

   private void fact(Fact fact) {
      this.canvas.text(fact.shownLabel(), fact.x(), fact.y(), 4950588, this.alpha);
      this.valueAtTheRight(fact, 6487869, this.alpha);
      if (!(fact.fraction() < 0.0)) {
         int cells = (fact.width() + 2) / 6;
         int lit = Canvas.round(fact.fraction() * cells);
         int y = fact.y() + 11;
         this.canvas.boxGlow(fact.x(), y, cellStart(lit, cells, fact.width()) - 2, 3, 0.4 * this.alpha);

         for (int i = 0; i < cells; i++) {
            int start = cellStart(i, cells, fact.width());
            this.canvas.fill(fact.x() + start, y, cellStart(i + 1, cells, fact.width()) - start - 2, 3, i < lit ? 6487869 : 1919508, this.alpha);
         }
      }
   }

   private void slider(Slider slider) {
      this.rowDot(slider);
      this.label(slider);
      int cells = slider.cells();
      int lit = slider.litCells();
      int y = slider.y() + 12;
      this.valueAtTheRight(slider, this.focused ? 13041588 : (isNothing(slider.value()) ? 4950588 : 6487869), this.alpha);
      if (lit > 0) {
         double strength = 0.4 + this.light * 0.5 + Math.max(0.0, 0.5 - this.change);
         this.canvas.boxGlow(slider.x(), y, cellStart(lit, cells, slider.width()) - 2, 3, strength * this.alpha);
      }

      for (int i = 0; i < cells; i++) {
         int start = cellStart(i, cells, slider.width());
         int width = cellStart(i + 1, cells, slider.width()) - start - 2;
         this.canvas.fill(slider.x() + start, y, width, 3, i < lit ? 6487869 : 1919508, this.alpha);
         if (i < lit) {
            double shimmer = this.motion ? Motion.sliderShimmer(this.ignition, i) : 0.0;
            double white = i == lit - 1 ? 0.55 + this.light * 0.45 : 0.0;
            this.canvas.fill(slider.x() + start, y, width, 3, 16777215, Math.max(Math.max(shimmer, white), this.light * 0.12));
         }
      }
   }

   private static boolean isNothing(String value) {
      return value.equals("OFF") || value.equals("None") || value.equals("0%");
   }

   private void toggle(Toggle toggle) {
      this.rowDot(toggle);
      this.label(toggle);
      boolean on = toggle.isOn();
      int x = toggle.right() - 6;
      this.box(x, toggle.y() + 1, on, 0.8 + this.light * 0.5 + Math.max(0.0, 1.0 - this.change * 2.0), this.boxFlash(), this.alpha);
      this.canvas.text(toggle.shownValue(), x - 7 - toggle.shownValueWidth(), toggle.y(), on ? this.brightIfFocused() : 4950588, this.alpha);
   }

   private double boxFlash() {
      return Math.max(Math.max(1.0 - this.change * 2.0, this.heat * 0.7), this.light * 0.5);
   }

   private void choice(Choice choice) {
      this.rowDot(choice);
      this.label(choice);
      this.box(
         choice.right() - 6, choice.y() + 1, choice.isChosen(), 0.8 + this.light * 0.5 + Math.max(0.0, 1.0 - this.change * 2.0), this.boxFlash(), this.alpha
      );
   }

   private void cycle(Cycle cycle) {
      this.rowDot(cycle);
      this.label(cycle);
      if (this.focused) {
         this.canvas.text(">", cycle.right() - 4, cycle.y(), 6487869, 1.0);
         this.canvas.text(cycle.shownValue(), cycle.right() - 9 - cycle.shownValueWidth(), cycle.y(), 13041588, 1.0);
         this.canvas.text("<", cycle.right() - 18 - cycle.shownValueWidth(), cycle.y(), 6487869, 1.0);
      } else {
         this.valueAtTheRight(cycle, cycle.isOff() ? 4950588 : 6487869, this.alpha);
      }
   }

   private void link(Link link) {
      this.rowDot(link);
      this.label(link);
      this.arrow(link, 0, this.brightIfFocused());
      this.canvas.text(link.shownValue(), link.right() - 10 - link.shownValueWidth(), link.y(), this.focused ? 6929748 : 4950588, this.alpha);
   }

   private void plus(PlusRow plus) {
      this.rowDot(plus);
      this.label(plus);
      this.sign("+", 5, plus, 0, this.brightIfFocused(), this.alpha);
   }

   private void fold(Fold fold) {
      this.rowDot(fold);
      this.label(fold);
      this.sign(fold.isOpen() ? "v" : ">", 5, fold, 0, this.brightIfFocused(), this.alpha);
      this.canvas.text(fold.shownValue(), fold.right() - 10 - fold.shownValueWidth(), fold.y(), this.focused ? 6929748 : 4950588, this.alpha);
   }

   private void key(KeyBind key) {
      this.rowDot(key);
      this.label(key);
      if (key.isListening()) {
         this.canvas.textGlow(key.shownValue(), key.right() - key.shownValueWidth(), key.y(), 1.0);
         this.valueAtTheRight(key, 16777215, this.motion ? 0.55 + 0.45 * Math.sin(this.time * 9.0) : 1.0);
      } else {
         this.valueAtTheRight(key, key.hasConflict() ? 16777215 : this.brightIfFocused(), this.alpha);
      }
   }

   private void field(TextField field) {
      this.rowDot(field);
      this.label(field);
      boolean editing = field.isEditing();
      int textX = field.right() - field.shownValueWidth() - (editing ? 5 : 0);
      this.canvas.text(field.shownValue(), textX, field.y(), field.isEmpty() ? 4950588 : this.brightIfFocused(), this.alpha);
      if (editing && (!this.motion || this.time % 1.0 < 0.6)) {
         int after = field.shownAfterCursor();
         this.canvas.fill(field.right() - (after == 0 ? 3 : 5 + after), field.y() - 1, 1, 9, 16777215);
      }

      int cells = field.cells();
      int lit = field.litCells();
      int y = field.y() + 12;
      if (editing) {
         this.canvas.boxGlow(field.x(), y, field.width(), 3, 0.35);
      }

      for (int i = 0; i < cells; i++) {
         int start = cellStart(i, cells, field.width());
         int width = cellStart(i + 1, cells, field.width()) - start - 2;
         this.canvas.fill(field.x() + start, y, width, 3, i < lit ? 6487869 : (editing ? 3115551 : 1919508), this.alpha);
         if (i == lit - 1) {
            this.canvas.fill(field.x() + start, y, width, 3, 16777215, 0.6);
         }
      }
   }

   private void entry(ListEntry entry, int index) {
      this.rowDot(entry);
      int x = entry.x();
      int y = entry.y();
      int size = entry.height();
      boolean chosen = entry.isChosen();
      ListEntry.Server server = entry.subject() instanceof ListEntry.Server asked ? asked : null;
      boolean reachable = server == null || server.isWaiting() || server.ping() > 0L;
      this.canvas.boxGlow(x, y, size, size, Math.max(this.light * 0.5, chosen ? 0.45 : 0.0));
      Picture picture = entry.subject().picture();
      if (server != null || picture == null) {
         this.canvas.fill(x, y, size, size, server == null ? 861194 : 0);
      }

      if (picture != null) {
         int inset = server == null ? 0 : 1;
         this.canvas.picture(picture, 1, x + inset, y + inset, picture.width(), picture.height(), reachable ? this.alpha : this.alpha * 0.4);
      }

      this.canvas.frame(x, y, size, size, this.frameColor(chosen), 1.0);
      int textX = x + 27;
      if (chosen) {
         this.canvas.textGlow(entry.shownLabel(), textX, y + 1, 0.6);
      }

      this.litText(entry.shownLabel(), textX, y + 1, chosen ? 6487869 : (reachable ? 6929748 : 4950588), this.alpha);
      this.canvas.text(entry.shownValue(), textX, y + 12, 4950588, this.alpha);
      if (server != null) {
         this.pingBars(entry.right() - 14, y + 1, server, index);
      } else if (chosen) {
         this.arrow(entry, 1, 6487869);
      }
   }

   private int frameColor(boolean chosen) {
      return this.focused ? 13041588 : (chosen ? 6487869 : 4950588);
   }

   private void pingBars(int x, int y, ListEntry.Server server, int row) {
      double scan = Motion.pingRowTime(server.sinceAsked(), row);
      boolean waiting = server.isWaiting();
      boolean scanning = this.motion && (waiting || scan < 0.7);
      boolean pale = this.motion && Math.min(scan - 0.7, server.sinceAnswer()) < 0.3;
      int lit = waiting ? 0 : Motion.pingBars(server.ping());

      for (int i = 0; i < 5; i++) {
         int height = 2 + i * 3 / 2;
         boolean on = scanning ? Motion.pingRunner(this.time, row) == i : i < lit;
         if (on) {
            this.canvas.boxGlow(x + i * 3, y + 8 - height, 2, height, 0.3 * this.alpha);
         }

         this.canvas.fill(x + i * 3, y + 8 - height, 2, height, on ? (!scanning && pale ? 13041588 : 6487869) : 1919508, this.alpha);
      }
   }

   private void pack(PackEntry pack) {
      this.rowDot(pack);
      int x = pack.x();
      int y = pack.y();
      int size = pack.height();
      this.canvas.boxGlow(x, y, size, size, this.light > 0.02 ? this.light * 0.5 : 0.0);
      this.canvas.fill(x, y, size, size, 861194);
      if (pack.icon() != null) {
         this.canvas.picture(pack.icon(), 1, x + 1, y + 1, size - 2, size - 2, 1.0);
      }

      this.canvas.frame(x, y, size, size, this.frameColor(pack.isActive()), 1.0);
      int textX = x + 31;
      this.litText(pack.shownLabel(), textX, y + 3, 6929748, 1.0);
      this.canvas.text(pack.shownValue(), textX, y + 14, 4950588, 1.0);
      if (this.focused) {
         this.sign(pack.isActive() ? "-" : "+", 5, pack, 3, 13041588, 1.0);
      }
   }

   private void wardrobe(WardrobeEntry entry) {
      this.rowDot(entry);
      int x = entry.x();
      int y = entry.y();
      int size = entry.height();
      this.canvas.boxGlow(x, y, size, size, this.light > 0.02 ? this.light * 0.5 : 0.0);
      this.canvas.fill(x, y, size, size, 861194);
      Picture icon = entry.icon();
      if (icon != null) {
         this.canvas.picture(icon, 1, x + 2, y + 2, size - 4, size - 4, 1.0);
      } else {
         this.canvas.fill(x + 5, y + 9, 10, 2, 4950588);
      }

      this.canvas.frame(x, y, size, size, this.frameColor(entry.isWorn()), 1.0);
      int textX = x + 27;
      this.litText(entry.shownLabel(), textX, y + 1, 6929748, 1.0);
      this.canvas.text(entry.shownValue(), textX, y + 12, 4950588, 1.0);
      int boxX = entry.right() - 6;
      if (entry.isWorn()) {
         this.box(boxX, y + 2, true, 0.9 + Math.max(0.0, 1.0 - this.change * 2.0), 1.0 - this.change * 2.0, 1.0);
      } else {
         this.canvas.frame(boxX, y + 2, 6, 6, this.focused ? 6929748 : 4950588, 1.0);
      }
   }

   private void world(WorldPicture view) {
      int x = view.x();
      int y = view.y();
      this.canvas.boxGlow(x, y, view.width(), view.height(), 0.2);
      int block = view.block(this.motion);
      Picture picture = view.inBlocks(block);
      if (picture == null) {
         this.canvas.fill(x, y, view.width(), view.height(), 861194, this.alpha);
      } else {
         this.canvas.picture(picture, block, x, y, view.width(), view.height(), this.alpha);
      }

      this.canvas.frame(x, y, view.width(), view.height(), 4950588, 1.0);
   }

   private void message(MessageText message) {
      int centre = this.menu.frame().centreX();

      for (int i = 0; i < message.headline().size(); i++) {
         this.canvas.centredText(message.headline().get(i), centre, message.y() + i * 12, 13041588, 1.0);
      }

      int y = message.y() + message.textY();

      for (int i = 0; i < message.lines().size(); i++) {
         this.canvas.centredText(message.lines().get(i), centre, y + i * 12, 6929748, 1.0);
      }
   }

   private void confirm(ConfirmText confirm) {
      int centre = this.menu.frame().centreX();
      this.canvas.centredText(confirm.shownLabel(), centre, confirm.y(), 13041588, 1.0);

      for (int i = 0; i < confirm.lines().size(); i++) {
         this.canvas.centredText(confirm.lines().get(i), centre, confirm.y() + 16 + i * 12, 6929748, 1.0);
      }
   }
}
