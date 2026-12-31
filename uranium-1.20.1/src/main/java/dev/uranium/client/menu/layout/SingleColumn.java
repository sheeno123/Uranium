package dev.uranium.client.menu.layout;

import dev.uranium.client.menu.text.TextWidth;
import dev.uranium.client.menu.widget.Widget;
import java.util.List;

public record SingleColumn(List<Widget> widgets) implements Arrangement {
   private static final int WIDTH = 200;
   private static final int PITCH = 15;
   private static final int CLOSE_REACH = 3;

   @Override
   public int arrange(Frame frame, TextWidth font) {
      int width = Math.min(200, frame.width() - 44);
      Column column = new Column(frame.centreX() - width / 2, 0, width);

      for (Widget widget : this.widgets) {
         widget.setReach(3);
         column.add(widget, 15);
      }

      return column.y();
   }
}
