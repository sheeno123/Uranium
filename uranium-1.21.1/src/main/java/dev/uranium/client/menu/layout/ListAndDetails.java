package dev.uranium.client.menu.layout;

import dev.uranium.client.menu.text.TextWidth;
import dev.uranium.client.menu.widget.Fact;
import dev.uranium.client.menu.widget.Heading;
import dev.uranium.client.menu.widget.ListEntry;
import dev.uranium.client.menu.widget.Widget;
import dev.uranium.client.menu.widget.WorldPicture;
import java.util.ArrayList;
import java.util.List;

public record ListAndDetails(List<Widget> list, List<Widget> below, List<Widget> details) implements Arrangement {
   private static final int ENTRY_PITCH = 27;
   private static final int EMPTY_PITCH = 20;
   private static final int AFTER_LIST = 4;
   private static final int FACT_PITCH = 14;
   private static final int BEFORE_ACTIONS = 6;
   private static final int BETWEEN_PARTS = 8;

   @Override
   public List<Widget> widgets() {
      List<Widget> all = new ArrayList<>(this.list);
      all.addAll(this.below);
      all.addAll(this.details);
      return all;
   }

   @Override
   public int arrange(Frame frame, TextWidth font) {
      Column left = new Column(frame.leftColumn(), 0, frame.columnWidth());

      for (Widget entry : this.list) {
         left.add(entry, entry instanceof ListEntry ? 27 : 20);
      }

      left.gap(4);

      for (Widget row : this.below) {
         left.add(row, 18);
      }

      if (this.details.isEmpty()) {
         return left.y();
      }

      Column right = new Column(frame.rightColumn(), frame.hasTwoColumns() ? 0 : left.y() + 8, frame.columnWidth());
      boolean facts = true;

      for (Widget row : this.details) {
         if (row instanceof WorldPicture picture) {
            right.add(picture, 98);
         } else if (row instanceof Heading heading) {
            right.add(heading, 1, 18);
         } else if (row instanceof Fact fact) {
            right.add(fact, 14);
         } else {
            if (facts) {
               right.gap(6);
               facts = false;
            }

            right.add(row, 18);
         }
      }

      return Math.max(left.y(), right.y());
   }
}
