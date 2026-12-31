package dev.uranium.client.menu.data;

import java.text.NumberFormat;
import java.util.Locale;

public final class Amounts {
   private static final int TICKS = 20;
   private static final int MINUTE = 60;
   private static final int HOUR = 3600;
   private static final int CM_PER_METER = 100;
   private static final int METERS_PER_KM = 1000;
   private static final int LONG_WAY_KM = 10;

   private Amounts() {
   }

   public static String time(int ticks, Locale locale) {
      int seconds = Math.max(0, ticks) / 20;
      if (seconds < 60) {
         return seconds + "s";
      } else {
         return seconds < 3600 ? seconds / 60 + "m " + seconds % 60 + "s" : number(seconds / 3600, locale) + "h " + seconds % 3600 / 60 + "m";
      }
   }

   public static String distance(int centimeters, Locale locale) {
      int meters = Math.max(0, centimeters) / 100;
      if (meters < 1000) {
         return meters + " m";
      }

      int tenths = meters / 100;
      if (tenths >= 100) {
         return number(tenths / 10, locale) + " km";
      }

      NumberFormat format = NumberFormat.getNumberInstance(locale);
      format.setMinimumFractionDigits(1);
      return format.format(tenths / 10.0) + " km";
   }

   public static String number(long number, Locale locale) {
      return NumberFormat.getIntegerInstance(locale).format(number);
   }
}
