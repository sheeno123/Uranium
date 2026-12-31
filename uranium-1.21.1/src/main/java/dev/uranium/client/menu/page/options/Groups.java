package dev.uranium.client.menu.page.options;

import dev.uranium.client.menu.layout.Columns;
import dev.uranium.client.menu.widget.Widget;
import java.util.Collection;
import java.util.List;

final class Groups {
   private Groups() {
   }

   static Columns arrange(List<List<Widget>> groups, int pitch) {
      int total = groups.stream().mapToInt(List::size).sum();
      int best = groups.size();
      int bestLength = Integer.MAX_VALUE;
      int left = 0;

      for (int i = 0; i <= groups.size(); i++) {
         int length = Math.max(left, total - left);
         if (length < bestLength) {
            best = i;
            bestLength = length;
         }

         left += i < groups.size() ? groups.get(i).size() : 0;
      }

      return new Columns(join(groups.subList(0, best)), join(groups.subList(best, groups.size())), pitch);
   }

   private static List<Widget> join(List<List<Widget>> groups) {
      return groups.stream().flatMap(Collection::stream).toList();
   }
}
