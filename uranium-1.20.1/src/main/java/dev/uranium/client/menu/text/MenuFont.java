package dev.uranium.client.menu.text;

import org.jetbrains.annotations.Nullable;

public final class MenuFont implements TextWidth {
   public static final int CELL = 8;
   private static final int GAP = 1;
   private static final int SPACE_WIDTH = 3;
   static final String[] SHEET = new String[]{"0123456789ABCDEF", "GHIJKLMNOPQRSTUV", "WXYZabcdefghijkl", "mnopqrstuvwxyz:.", ",-+%/()&'!?<>[]ñ", "çêü"};
   private final @Nullable Shape[] letters = new Shape[256];

   public MenuFont(MenuFont.Sheet sheet) {
      for (int row = 0; row < SHEET.length; row++) {
         for (int column = 0; column < SHEET[row].length(); column++) {
            this.letters[SHEET[row].charAt(column)] = read(sheet, column * 8, row * 8);
         }
      }

      this.letters[32] = new Shape(3, 8, new boolean[24]);
   }

   private static Shape read(MenuFont.Sheet sheet, int left, int top) {
      int width = 1;

      for (int x = 0; x < 8; x++) {
         for (int y = 0; y < 8; y++) {
            if (sheet.isLit(left + x, top + y)) {
               width = x + 1;
            }
         }
      }

      boolean[] lit = new boolean[width * 8];

      for (int i = 0; i < lit.length; i++) {
         lit[i] = sheet.isLit(left + i % width, top + i / width);
      }

      return new Shape(width, 8, lit);
   }

   public @Nullable Shape letter(char c) {
      return c < 256 ? this.letters[c] : null;
   }

   public boolean canWrite(String text) {
      for (int i = 0; i < text.length(); i++) {
         if (this.letter(text.charAt(i)) == null) {
            return false;
         }
      }

      return true;
   }

   @Override
   public int of(String text) {
      int width = 0;

      for (int i = 0; i < text.length(); i++) {
         width += this.known(text.charAt(i)).width() + 1;
      }

      return Math.max(0, width - 1);
   }

   private Shape known(char c) {
      Shape letter = this.letter(c);
      return letter == null ? this.letters[63] : letter;
   }

   public Shape shape(String text) {
      int width = Math.max(1, this.of(text));
      boolean[] lit = new boolean[width * 8];
      int left = 0;

      for (int i = 0; i < text.length(); i++) {
         Shape letter = this.known(text.charAt(i));

         for (int y = 0; y < 8; y++) {
            System.arraycopy(letter.lit(), y * letter.width(), lit, y * width + left, letter.width());
         }

         left += letter.width() + 1;
      }

      return new Shape(width, 8, lit);
   }

   @FunctionalInterface
   public interface Sheet {
      boolean isLit(int var1, int var2);
   }
}
