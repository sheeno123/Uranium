package dev.uranium.client.menu.data;

import java.util.Locale;

public final class WorldSize {
   private static final long MEGABYTE = 1048576L;
   private static final long GIGABYTE = 1073741824L;

   private WorldSize() {
   }

   public static String text(long bytes, Locale locale) {
      long megabytes = (bytes + 1048576L - 1L) / 1048576L;
      return megabytes < 1024L ? megabytes + " MB" : String.format(locale, "%.1f GB", (float)bytes / 1.0737418E9F);
   }
}
