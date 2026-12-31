package dev.uranium.loader;

public final class Frames {
   static Runnable after = () -> {
   };

   private Frames() {
   }

   public static void drawn() {
      after.run();
   }
}
