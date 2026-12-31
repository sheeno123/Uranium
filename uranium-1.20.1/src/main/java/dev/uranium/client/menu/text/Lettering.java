package dev.uranium.client.menu.text;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.jetbrains.annotations.Nullable;

public record Lettering(@Nullable Shape[] letters, int[] left, int cell, int width) {
   private static final int TITLE_CELL = 2;
   private static final int TITLE_GAP = 4;
   private static final int LOGO_CELL = 4;
   private static final int LOGO_GAP = 12;

   public static @Nullable Lettering title(String text, MenuFont font) {
      if (!font.canWrite(text)) {
         return null;
      }

      Shape[] shapes = new Shape[text.length()];
      Arrays.setAll(shapes, ix -> font.letter(text.charAt(ix)));
      Lettering line = line(shapes, 2, 4);

      for (int i = 0; i < shapes.length; i++) {
         if (text.charAt(i) == ' ') {
            line.letters[i] = null;
         }
      }

      return line;
   }

   public static Lettering logo(MenuFont.Sheet picture, int width, int height) {
      List<Shape> letters = new ArrayList<>();
      int columns = width / 4;
      int rows = height / 4;

      for (int x = 0; x < columns; x++) {
         int start = x;

         while (x < columns && hasInk(picture, x, rows)) {
            x++;
         }

         if (x > start) {
            int letterWidth = x - start;
            boolean[] lit = new boolean[letterWidth * 8];

            for (int i = 0; i < letterWidth * rows; i++) {
               lit[i] = picture.isLit((start + i % letterWidth) * 4, i / letterWidth * 4);
            }

            letters.add(new Shape(letterWidth, 8, lit));
         }
      }

      return line(letters.toArray(Shape[]::new), 4, 12);
   }

   private static boolean hasInk(MenuFont.Sheet picture, int column, int rows) {
      for (int y = 0; y < rows; y++) {
         if (picture.isLit(column * 4, y * 4)) {
            return true;
         }
      }

      return false;
   }

   private static Lettering line(Shape[] letters, int cell, int gap) {
      int[] left = new int[letters.length];
      int x = 0;

      for (int i = 0; i < letters.length; i++) {
         left[i] = x;
         x += letters[i].width() * cell + gap;
      }

      return new Lettering(letters, left, cell, x - gap);
   }

   public int count() {
      return this.letters.length;
   }

   public int widthOf(int letter) {
      Shape shape = this.letters[letter];
      return shape == null ? 0 : shape.width() * this.cell;
   }

   public int height() {
      return 8 * this.cell;
   }
}
