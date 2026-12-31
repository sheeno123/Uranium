package dev.uranium.client.menu.layout;

import dev.uranium.client.menu.text.TextWidth;
import dev.uranium.client.menu.widget.Link;
import dev.uranium.client.menu.widget.Widget;
import java.util.List;

public record Rows(List<Widget> widgets, boolean soloFirst) implements Arrangement {
   static final int ROW = 18;
   private static final int TALL_ROW = 25;
   private static final int BEFORE_LINKS = 6;

   public Rows(List<Widget> widgets) {
      this(widgets, false);
   }

   @Override
   public int arrange(Frame frame, TextWidth font) {
      int width = frame.columnWidth();
      int perRow = frame.hasTwoColumns() ? 2 : 1;
      int y = 0;
      int start = 0;
      if (this.soloFirst && !this.widgets.isEmpty()) {
         Widget first = this.widgets.get(0);
         first.place(frame.onlyColumn(), y, width, first.rowHeight());
         y += first.isTall() ? 25 : 18;
         start = 1;
      }

      int remaining = this.widgets.size() - start;
      int left = remaining == 1 && start == 0 ? frame.onlyColumn() : frame.leftColumn();
      int i = start;

      while (i < this.widgets.size()) {
         Widget first = this.widgets.get(i);
         Widget second = perRow == 2 && i + 1 < this.widgets.size() ? this.widgets.get(i + 1) : null;
         if (first instanceof Link && i > 0 && !(this.widgets.get(i - 1) instanceof Link)) {
            y += 6;
         }

         first.place(left, y, width, first.rowHeight());
         if (second != null) {
            second.place(frame.rightColumn(), y, width, second.rowHeight());
         }

         y += first.isTall() || second != null && second.isTall() ? 25 : 18;
         i += second != null ? 2 : 1;
      }

      return y;
   }
}
