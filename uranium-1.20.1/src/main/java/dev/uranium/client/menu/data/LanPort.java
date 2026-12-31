package dev.uranium.client.menu.data;

public final class LanPort {
   public static final int LONGEST = 5;
   private static final int FIRST = 1024;
   private static final int LAST = 65535;

   private LanPort() {
   }

   public static boolean isDigit(int codePoint) {
      return codePoint >= 48 && codePoint <= 57;
   }

   public static int parse(String text) {
      if (!text.isEmpty() && text.length() <= 5 && text.chars().allMatch(LanPort::isDigit)) {
         int port = Integer.parseInt(text);
         return port >= 1024 && port <= 65535 ? port : -1;
      } else {
         return -1;
      }
   }
}
