package dev.uranium.client.menu.page.servers;

import dev.uranium.client.menu.layout.Arrangement;
import dev.uranium.client.menu.layout.Rows;
import dev.uranium.client.menu.page.Page;
import dev.uranium.client.menu.page.Words;
import dev.uranium.client.menu.widget.MenuItem;
import java.util.List;
import net.minecraft.client.gui.screens.DirectJoinServerScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.CommonComponents;

final class DirectPage extends Page {
   private final ServersPage servers;
   private String address = this.minecraft.options.lastMpIp;

   DirectPage(ServersPage servers) {
      super("uranium.direct", "selectServer.direct", servers);
      this.servers = servers;
   }

   @Override
   protected Screen vanilla() {
      ServerData server = new ServerData(I18n.get("selectServer.defaultName"), "", ServerData.Type.OTHER);
      return new DirectJoinServerScreen(this.servers, join -> {
         if (join) {
            this.servers.joinDirectly(server.ip);
         } else {
            this.onClose();
         }
      }, server);
   }

   @Override
   protected Arrangement content() {
      return new Rows(List.of(ServerPage.addressField(this.address, address -> this.address = address)));
   }

   @Override
   protected List<MenuItem> footer() {
      return List.of(
         new MenuItem("join", Words.of("uranium.direct.join", "selectServer.select"), this::join),
         new MenuItem("cancel", CommonComponents.GUI_CANCEL.getString(), () -> this.goBack())
      );
   }

   private void join() {
      if (ServerPage.isAddress(this.address)) {
         this.servers.joinDirectly(this.address);
      } else {
         this.menu.refuse(ServerPage.whyNot(this.address));
      }
   }

   @Override
   public void removed() {
      super.removed();
      if (!this.address.equals(this.minecraft.options.lastMpIp)) {
         this.minecraft.options.lastMpIp = this.address;
         this.minecraft.options.save();
      }
   }
}
