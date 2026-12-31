package dev.uranium.client.menu.layout;

import dev.uranium.client.menu.widget.Widget;

final class Column {
   private final int x;
   private final int width;
   private int y;

   Column(int x, int y, int width) {
      this.x = x;
      this.y = y;
      this.width = width;
   }

   void add(Widget widget, int pitch) {
      this.add(widget, 0, pitch);
   }

   void add(Widget widget, int lower, int pitch) {
      widget.place(this.x, this.y + lower, this.width, widget.rowHeight());
      this.y += pitch;
   }

   void gap(int height) {
      this.y += height;
   }

   int y() {
      return this.y;
   }
}
