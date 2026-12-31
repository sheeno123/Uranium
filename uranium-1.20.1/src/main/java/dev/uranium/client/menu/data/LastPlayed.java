package dev.uranium.client.menu.data;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.Locale;
import org.jetbrains.annotations.Nullable;

public final class LastPlayed {
   private LastPlayed() {
   }

   public static String text(long millis, ZonedDateTime now, Locale locale, LastPlayed.@Nullable Words words) {
      LocalDate day = Instant.ofEpochMilli(millis).atZone(now.getZone()).toLocalDate();
      LocalDate today = now.toLocalDate();
      if (words != null && day.equals(today)) {
         return words.today;
      } else {
         return words != null && day.equals(today.minusDays(1L)) ? words.yesterday : date(day, locale);
      }
   }

   private static String date(LocalDate day, Locale locale) {
      return DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale).format(day);
   }

   public record Words(String today, String yesterday) {
   }
}
