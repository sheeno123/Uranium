package dev.uranium.client.menu.layout;

import dev.uranium.client.menu.text.TextWidth;
import dev.uranium.client.menu.widget.ConfirmText;
import dev.uranium.client.menu.widget.LoadingView;
import dev.uranium.client.menu.widget.Widget;
import java.util.List;

public record Middle(Widget widget) implements Arrangement {
   private static final int QUESTION_Y = 40;
   private static final int QUESTION_HEIGHT = 70;
   private static final int MARGIN = 12;

   @Override
   public List<Widget> widgets() {
      return List.of(this.widget);
   }

   @Override
   public int arrange(Frame frame, TextWidth font) {
      if (this.widget instanceof LoadingView) {
         this.widget.place(frame.centreX() - 80, 0, 160, this.widget.rowHeight());
         return this.widget.rowHeight();
      } else {
         int height = this.widget instanceof ConfirmText text ? text.wrap(frame.width() - 24, font) : 30;
         this.widget.place(12, 40, frame.width() - 24, height);
         return 40 + height;
      }
   }
}
