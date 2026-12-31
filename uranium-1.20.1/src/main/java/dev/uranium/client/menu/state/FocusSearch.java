package dev.uranium.client.menu.state;

import dev.uranium.client.menu.layout.Frame;
import dev.uranium.client.menu.widget.Widget;
import java.util.List;
import org.jetbrains.annotations.Nullable;

final class FocusSearch {
   private static final double SAME_ROW = 14.0;
   private static final double SIDEWAYS_COST = 3.0;
   private static final double UP_AND_DOWN_COST = 0.6;
   private static final double MUST_MOVE = 2.0;

   private FocusSearch() {
   }

   static @Nullable Widget towards(List<Widget> widgets, Widget from, int dx, int dy) {
      Widget best = nearest(widgets, from, dx, dy, 14.0);
      return best == null && dx != 0 && from.isFixed() ? nearest(widgets, from, dx, dy, Double.MAX_VALUE) : best;
   }

   private static @Nullable Widget nearest(List<Widget> widgets, Widget from, int dx, int dy, double reach) {
      Widget best = null;
      double bestCost = Double.MAX_VALUE;

      for (int i = 0; i < widgets.size(); i++) {
         Widget widget = widgets.get(i);
         if (widget != from && widget.canFocus()) {
            double x = widget.x() + widget.width() / 2.0 - from.x() - from.width() / 2.0;
            double y = widget.y() - from.y();
            double along = dx != 0 ? x * dx : y * dy;
            double cost = along + (dx != 0 ? Math.abs(y) * 3.0 : Math.abs(x) * 0.6);
            if (along > 2.0 && cost < bestCost && (dx == 0 || Math.abs(y) < reach)) {
               bestCost = cost;
               best = widget;
            }
         }
      }

      return best;
   }

   static @Nullable Widget after(List<Widget> widgets, @Nullable Widget from, int direction) {
      int start = from == null ? -1 : widgets.indexOf(from);

      for (int step = 1; step <= widgets.size(); step++) {
         Widget widget = widgets.get(Math.floorMod(start + step * direction, widgets.size()));
         if (widget.canFocus()) {
            return widget;
         }
      }

      return null;
   }

   static @Nullable Widget at(List<Widget> widgets, Frame frame, double x, double y) {
      boolean inView = y >= frame.viewTop() - 6 && y <= frame.viewBottom() + 2;

      for (int i = 0; i < widgets.size(); i++) {
         Widget widget = widgets.get(i);
         if (widget.canFocus() && (inView || widget.isFixed()) && widget.isHit(x, y)) {
            return widget;
         }
      }

      return null;
   }
}
