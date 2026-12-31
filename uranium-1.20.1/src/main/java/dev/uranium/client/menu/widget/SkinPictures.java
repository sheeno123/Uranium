package dev.uranium.client.menu.widget;

public final class SkinPictures {
   private static final int SIZE = 64;
   private static final int OLD_HEIGHT = 32;
   private static final int ICON = 16;
   private static final int CAPE_WIDTH = 10;
   private static final int LARGEST_CAPE = 1024;
   private static final int WINGS_LEFT = 22;
   private static final int WINGS_RIGHT = 46;
   private static final int WINGS_HEIGHT = 22;

   private SkinPictures() {
   }

   public static Picture face(Picture skin) {
      int[] icon = new int[256];

      for (int i = 0; i < icon.length; i++) {
         int x = i % 16 / 2;
         int y = i / 16 / 2;
         int hat = skin.argb()[(8 + y) * 64 + 40 + x];
         icon[i] = over(hat, skin.argb()[(8 + y) * 64 + 8 + x]);
      }

      return new Picture(16, 16, icon);
   }

   private static int over(int top, int below) {
      int alpha = top >>> 24;
      int result = Math.max(alpha, below >>> 24) << 24;

      for (int shift = 0; shift < 24; shift += 8) {
         result |= ((top >> shift & 0xFF) * alpha + (below >> shift & 0xFF) * (255 - alpha) + 127) / 255 << shift;
      }

      return result;
   }

   public static Picture capeFront(Picture cape) {
      int scale = cape.width() / 64;
      int[] icon = new int[256];

      for (int y = 0; y < 16; y++) {
         for (int x = 0; x < 10; x++) {
            icon[y * 16 + 3 + x] = cape.argb()[((1 + y) * scale + scale / 2) * cape.width() + (1 + x) * scale + scale / 2];
         }
      }

      return new Picture(16, 16, icon);
   }

   public static boolean isSlim(Picture skin) {
      return skin.argb()[1334] >>> 24 == 0;
   }

   public static boolean isSkin(int width, int height) {
      return width == 64 && (height == 64 || height == 32);
   }

   public static boolean isCape(int width, int height) {
      return width >= 64 && width <= 1024 && width % 64 == 0 && height * 2 == width;
   }

   public static boolean hasWings(Picture cape) {
      int scale = cape.width() / 64;

      for (int y = 0; y < 22 * scale; y++) {
         for (int x = 22 * scale; x < 46 * scale; x++) {
            if (cape.argb()[y * cape.width() + x] >>> 24 != 0) {
               return true;
            }
         }
      }

      return false;
   }
}
