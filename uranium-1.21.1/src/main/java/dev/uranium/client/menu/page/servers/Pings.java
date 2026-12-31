package dev.uranium.client.menu.page.servers;

import com.google.common.util.concurrent.ThreadFactoryBuilder;
import dev.uranium.Uranium;
import dev.uranium.client.menu.data.PictureFile;
import dev.uranium.client.menu.draw.MenuFiles;
import dev.uranium.client.menu.widget.Picture;
import java.io.IOException;
import java.net.UnknownHostException;
import java.util.Arrays;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerStatusPinger;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.SharedConstants;
import net.minecraft.Util;

final class Pings {
   private static final ExecutorService THREADS = Executors.newFixedThreadPool(
      5, new ThreadFactoryBuilder().setNameFormat("Uranium Server Pinger #%d").setDaemon(true).build()
   );
   private static final int ICON = 18;
   private static final Component CANNOT_RESOLVE = Component.translatable("multiplayer.status.cannot_resolve");
   private static final Component CANNOT_CONNECT = Component.translatable("multiplayer.status.cannot_connect");
   private final Minecraft game = Minecraft.getInstance();
   private final ServerStatusPinger pinger = new ServerStatusPinger();
   private final Picture noIcon = MenuFiles.picture("gui/icon/server_default").fill(18, 18);
   private final Consumer<Server> newIcon;

   Pings(Consumer<Server> newIcon) {
      this.newIcon = newIcon;
   }

   Server watch(ServerData data) {
      Server server = new Server(data, this.noIcon);
      this.readIcon(server);
      return server;
   }

   void ask(Server server) {
      ServerData data = server.data();
      if (data.state() == ServerData.State.INITIAL) {
         data.setState(ServerData.State.PINGING);
         data.ping = -2L;
         data.motd = CommonComponents.EMPTY;
         data.status = CommonComponents.EMPTY;
         THREADS.execute(() -> {
            try {
               this.pinger.pingServer(data, () -> this.game.execute(() -> {
                  this.newIcon.accept(server);
                  this.readIcon(server);
               }), () -> data.setState(data.protocol == SharedConstants.getCurrentVersion().getProtocolVersion() ? ServerData.State.SUCCESSFUL : ServerData.State.INCOMPATIBLE));
            } catch (UnknownHostException e) {
               data.setState(ServerData.State.UNREACHABLE);
               data.ping = -1L;
               data.motd = CANNOT_RESOLVE;
            } catch (Exception e) {
               data.setState(ServerData.State.UNREACHABLE);
               data.ping = -1L;
               data.motd = CANNOT_CONNECT;
            }
         });
      }
   }

   void tick() {
      this.pinger.tick();
   }

   void stop() {
      this.pinger.removeAll();
   }

   private void readIcon(Server server) {
      byte[] bytes = server.data().getIconBytes();
      if (bytes == null) {
         server.setIcon(this.noIcon, null);
      } else if (!Arrays.equals(bytes, server.iconBytes())) {
         Util.ioPool().execute(() -> {
            Picture icon;
            try {
               icon = PictureFile.read(bytes).fill(18, 18);
            } catch (IOException | RuntimeException e) {
               Uranium.LOGGER.warn("Could not read the icon of a server: {}", e.toString());
               this.game.execute(() -> {
                  server.data().setIconBytes(null);
                  this.newIcon.accept(server);
               });
               return;
            }

            this.game.execute(() -> server.setIcon(icon, bytes));
         });
      }
   }
}
