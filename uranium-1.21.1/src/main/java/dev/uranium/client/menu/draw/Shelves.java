package dev.uranium.client.menu.draw;

import it.unimi.dsi.fastutil.ints.Int2ObjectAVLTreeMap;

public final class Shelves {
   public static final int NO_ROOM = -1;
   private static final int STEP = 8;
   private static final int GAP = 1;
   private final int size;
   private final Int2ObjectAVLTreeMap<Shelves.Shelf> open = new Int2ObjectAVLTreeMap();
   private int nextShelf;

   public Shelves(int size) {
      this.size = size;
   }

   public int place(int width, int height) {
      int needed = (height + 1 + 8 - 1) / 8 * 8;
      Shelves.Shelf shelf = (Shelves.Shelf)this.open.get(needed);
      if (shelf == null || shelf.used + width > this.size) {
         if (width > this.size || this.nextShelf + needed > this.size) {
            return -1;
         }

         shelf = new Shelves.Shelf(this.nextShelf);
         this.open.put(needed, shelf);
         this.nextShelf += needed;
      }

      int place = shelf.y << 16 | shelf.used;
      shelf.used += width + 1;
      return place;
   }

   public void clear() {
      this.open.clear();
      this.nextShelf = 0;
   }

   private static final class Shelf {
      private final int y;
      private int used;

      private Shelf(int y) {
         this.y = y;
      }
   }
}
