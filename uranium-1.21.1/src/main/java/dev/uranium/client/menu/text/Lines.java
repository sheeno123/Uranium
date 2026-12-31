package dev.uranium.client.menu.text;

import java.util.ArrayList;
import java.util.List;

public final class Lines {
   private static final String CUT = "...";

   private Lines() {
   }

   public static List<String> wrap(String text, int width, TextWidth font) {
      List<String> lines = new ArrayList<>();
      String line = "";

      for (String word : text.split(" ")) {
         String longer = line.isEmpty() ? word : line + " " + word;
         if (font.of(longer) <= width) {
            line = longer;
         } else {
            if (!line.isEmpty()) {
               lines.add(line);
            }

            line = word;

            while (font.of(line) > width && line.codePointCount(0, line.length()) > 1) {
               int end = fitting(line, width, font);
               lines.add(line.substring(0, end));
               line = line.substring(end);
            }
         }
      }

      lines.add(line);
      return lines;
   }

   private static int fitting(String text, int width, TextWidth font) {
      int end = text.offsetByCodePoints(0, 1);

      while (end < text.length() && font.of(text.substring(0, text.offsetByCodePoints(end, 1))) <= width) {
         end = text.offsetByCodePoints(end, 1);
      }

      return end;
   }

   public static List<String> paragraphs(String text, int width, TextWidth font) {
      return text.isBlank() ? List.of() : text.strip().lines().flatMap(paragraph -> wrap(paragraph.stripTrailing(), width, font).stream()).toList();
   }

   public static String clip(String text, int width, TextWidth font) {
      if (font.of(text) <= width) {
         return text;
      }

      int end = 0;
      int fits = 0;
      int tooLong = text.codePointCount(0, text.length());

      while (tooLong - fits > 1) {
         int middle = (fits + tooLong) / 2;
         int cut = text.offsetByCodePoints(0, middle);
         if (font.of(text.substring(0, cut).stripTrailing() + "...") <= width) {
            fits = middle;
            end = cut;
         } else {
            tooLong = middle;
         }
      }

      return end == 0 ? "" : text.substring(0, end).stripTrailing() + "...";
   }

   public static String tail(String text, int width, TextWidth font) {
      String shown = text;

      while (!shown.isEmpty() && font.of(shown) > width) {
         shown = shown.substring(shown.offsetByCodePoints(0, 1));
      }

      return shown;
   }
}
