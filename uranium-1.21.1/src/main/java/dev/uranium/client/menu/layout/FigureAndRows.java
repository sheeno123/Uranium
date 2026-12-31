package dev.uranium.client.menu.layout;

import dev.uranium.client.menu.text.TextWidth;
import dev.uranium.client.menu.widget.FigureView;
import dev.uranium.client.menu.widget.Heading;
import dev.uranium.client.menu.widget.Link;
import dev.uranium.client.menu.widget.WardrobeEntry;
import dev.uranium.client.menu.widget.Widget;
import java.util.ArrayList;
import java.util.List;

public record FigureAndRows(FigureView figure, List<Widget> rows) implements Arrangement {
   private static final int BELOW_FIGURE = 160;
   private static final int HEADING_PITCH = 16;
   private static final int ENTRY_PITCH = 25;
   private static final int BEFORE_HEADING = 5;
   private static final int AFTER_ENTRIES = 3;
   private static final int AFTER_LINKS = 6;

   @Override
   public List<Widget> widgets() {
      List<Widget> all = new ArrayList<>();
      all.add(this.figure);
      all.addAll(this.rows);
      return all;
   }

   @Override
   public int arrange(Frame frame, TextWidth font) {
      boolean beside = frame.hasTwoColumns();
      this.figure.place(beside ? frame.leftColumn() : frame.centreX() - 79, 0, 158, beside ? 196 : 150);
      this.figure.setStaying(beside && frame.viewHeight() >= 196);
      Column column = new Column(frame.rightColumn(), beside ? 2 : 160, frame.columnWidth());
      Widget above = null;

      for (Widget row : this.rows) {
         if (above != null) {
            column.gap(gap(above, row));
         }

         column.add(row, row instanceof Heading ? 16 : (!(row instanceof WardrobeEntry) && !row.isTall() ? 18 : 25));
         above = row;
      }

      return Math.max(column.y(), beside ? 196 : 0);
   }

   private static int gap(Widget above, Widget row) {
      if (row instanceof Heading) {
         return 5;
      } else if (above instanceof WardrobeEntry && !(row instanceof WardrobeEntry)) {
         return 3;
      } else {
         return above instanceof Link && !(row instanceof Link) ? 6 : 0;
      }
   }
}
