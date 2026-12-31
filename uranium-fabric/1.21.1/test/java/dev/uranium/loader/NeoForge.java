package dev.uranium.loader;

import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

public final class NeoForge {
   public static final NeoForge EVENT_BUS = new NeoForge();

   private NeoForge() {
   }

   public void addListener(Ticks listener) {
      ClientTickEvents.END_CLIENT_TICK.register(game -> listener.accept(new ClientTickEvent.Post()));
   }

   public void addListener(Drawn listener) {
      Frames.after = () -> listener.accept(new RenderFrameEvent.Post());
   }

   public interface Ticks extends Consumer<ClientTickEvent.Post> {
   }

   public interface Drawn extends Consumer<RenderFrameEvent.Post> {
   }
}
