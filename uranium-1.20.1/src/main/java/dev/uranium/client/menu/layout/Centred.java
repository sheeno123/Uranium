package dev.uranium.client.menu.layout;

import dev.uranium.client.menu.text.TextWidth;
import dev.uranium.client.menu.widget.MenuItem;
import dev.uranium.client.menu.widget.Widget;
import java.util.List;

public record Centred(List<MenuItem> items, boolean belowLogo, int gapBefore) implements Arrangement {
   private static final int PITCH = 24;
   private static final int GROUP_GAP = 10;
   private static final int BELOW_LOGO = 14;
   private static final int FOOTER_MARGIN = 24;
   private static final int FOOTER_LINE = 16;
   private static final int SMALLEST_GAP = 30;

   public Centred(List<MenuItem> items, boolean belowLogo) {
      this(items, belowLogo, -1);
   }

   public static void footer(Frame frame, List<MenuItem> items, TextWidth font) {
      int room = frame.width() - 48;
      int end = items.size();

      for (int line = 0; end > 0; line++) {
         int start = end - 1;
         int words = font.of(items.get(start).label());

         while (start > 0 && words + font.of(items.get(start - 1).label()) + 30 * (end - start) <= room) {
            words += font.of(items.get(--start).label());
         }

         int gaps = end - start - 1;
         footerLine(frame, items.subList(start, end), words, gaps == 0 ? 0 : Math.min(60, (room - words) / gaps), frame.footerY() - line * 16, font);
         end = start;
      }
   }

   private static void footerLine(Frame frame, List<MenuItem> items, int words, int gap, int y, TextWidth font) {
      int x = frame.centreX() - (int)Math.round((words + gap * (items.size() - 1)) / 2.0);

      for (MenuItem item : items) {
         int width = font.of(item.label());
         item.setPaired(items.size() > 1);
         item.fix(x, y, width, item.rowHeight());
         x += width + gap;
      }
   }

   @Override
   public List<Widget> widgets() {
      return List.copyOf(this.items);
   }

   @Override
   public int arrange(Frame frame, TextWidth font) {
      boolean hasGap = this.gapBefore > 0 && this.gapBefore < this.items.size();
      int extra = hasGap ? 10 : 0;
      int y = this.belowLogo ? frame.centreY() - 14 : frame.centreY() - ((this.items.size() - 1) * 24 + extra) / 2;

      for (int i = 0; i < this.items.size(); i++) {
         if (hasGap && i == this.gapBefore) {
            y += 10;
         }

         MenuItem item = this.items.get(i);
         int width = font.of(item.label());
         item.fix(frame.centreX() - (width >> 1), y, width, item.rowHeight());
         y += 24;
      }

      return 0;
   }
}
