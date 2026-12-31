package dev.uranium.client.view;

final class InBetween {
   static final int PERCENT = 100;

   private InBetween() {
   }

   static int whole(int percent) {
      return (percent + PERCENT - 1) / PERCENT;
   }

   static double exact(int percent, int option, int fits, boolean onlyWhole) {
      return percent > 0 && !onlyWhole && whole(percent) == option ? Math.min(fits, percent / 100.0) : fits;
   }
}
