package dev.uranium.loader;

import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

public final class MinecraftForge {
   public static final MinecraftForge EVENT_BUS = new MinecraftForge();

   private MinecraftForge() {
   }

   public void addListener(Ticks listener) {
      ClientTickEvents.END_CLIENT_TICK.register(game -> listener.accept(new TickEvent.ClientTickEvent()));
   }

   public void addListener(Drawn listener) {
      Frames.after = () -> listener.accept(new TickEvent.RenderTickEvent());
   }

   public interface Ticks extends Consumer<TickEvent.ClientTickEvent> {
   }

   public interface Drawn extends Consumer<TickEvent.RenderTickEvent> {
   }
}
