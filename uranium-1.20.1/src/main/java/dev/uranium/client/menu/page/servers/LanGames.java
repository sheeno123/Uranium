package dev.uranium.client.menu.page.servers;

import dev.uranium.Uranium;
import dev.uranium.client.menu.widget.ListEntry;
import dev.uranium.client.menu.widget.Picture;
import java.io.IOException;
import java.util.List;
import net.minecraft.client.GameNarrator;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.client.server.LanServer;
import net.minecraft.client.server.LanServerDetection.LanServerDetector;
import net.minecraft.client.server.LanServerDetection.LanServerList;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

final class LanGames {
   private LanServerList found = new LanServerList();
   private @Nullable LanServerDetector detector;
   private int count;

   void listen() {
      this.stop();
      this.found = new LanServerList();
      this.count = 0;

      try {
         this.detector = new LanServerDetector(this.found);
         this.detector.start();
      } catch (IOException e) {
         Uranium.LOGGER.warn("Cannot look for worlds in the local network: {}", e.toString());
      }
   }

   void stop() {
      if (this.detector != null) {
         this.detector.interrupt();
         this.detector = null;
      }
   }

   @Nullable List<LanServer> takeNew(GameNarrator narrator) {
      List<LanServer> servers = this.found.takeDirtyServers();
      if (servers != null) {
         for (LanServer server : servers.subList(Math.min(this.count, servers.size()), servers.size())) {
            Component name = Component.empty().append(Component.translatable("lanServer.title")).append(CommonComponents.SPACE).append(server.getMotd());
            narrator.say(Component.translatable("multiplayer.lan.server_found", name));
         }

         this.count = servers.size();
      }

      return servers;
   }

   record Game(LanServer server, Picture picture) implements ListEntry.Subject {
      @Override
      public String name() {
         return this.server.getMotd();
      }

      @Override
      public String detail() {
         return I18n.get("lanServer.title");
      }
   }
}
