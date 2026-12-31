package dev.uranium.client.menu.layout;

import dev.uranium.client.menu.text.TextWidth;
import dev.uranium.client.menu.widget.PackEntry;
import dev.uranium.client.menu.widget.Widget;
import java.util.ArrayList;
import java.util.List;

public record PackLists(List<Widget> available, List<Widget> active) implements Arrangement {
   private static final int HEADING_PITCH = 17;
   private static final int PACK_PITCH = 29;
   private static final int BETWEEN_PARTS = 8;

   @Override
   public List<Widget> widgets() {
      List<Widget> all = new ArrayList<>(this.available);
      all.addAll(this.active);
      return all;
   }

   @Override
   public int arrange(Frame frame, TextWidth font) {
      int leftEnd = fill(new Column(frame.leftColumn(), 0, frame.columnWidth()), this.available);
      int rightStart = frame.hasTwoColumns() ? 0 : leftEnd + 8;
      return Math.max(leftEnd, fill(new Column(frame.rightColumn(), rightStart, frame.columnWidth()), this.active));
   }

   private static int fill(Column column, List<Widget> widgets) {
      for (Widget widget : widgets) {
         column.add(widget, widget instanceof PackEntry ? 29 : 17);
      }

      return column.y();
   }
}
