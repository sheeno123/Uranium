package dev.uranium.loader;

public class TickEvent {
   public final Phase phase = Phase.END;

   public enum Phase {
      START,
      END
   }

   public static final class ClientTickEvent extends TickEvent {
   }

   public static final class RenderTickEvent extends TickEvent {
   }
}
