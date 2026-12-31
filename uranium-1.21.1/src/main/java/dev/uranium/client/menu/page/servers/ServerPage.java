package dev.uranium.client.menu.page.servers;

import dev.uranium.client.menu.layout.Arrangement;
import dev.uranium.client.menu.layout.Rows;
import dev.uranium.client.menu.page.Make;
import dev.uranium.client.menu.page.Page;
import dev.uranium.client.menu.page.Words;
import dev.uranium.client.menu.widget.MenuItem;
import dev.uranium.client.menu.widget.TextField;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.gui.screens.EditServerScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerData.ServerPackStatus;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.network.chat.CommonComponents;
import javax.annotation.Nullable;

final class ServerPage extends Page {
   static final int LONGEST_ADDRESS = 128;
   static final int FULL_ADDRESS = 40;
   private static final int LONGEST_NAME = 32;
   private static final int FULL_NAME = 22;
   private static final List<ServerPackStatus> PACKS = List.of(ServerPackStatus.PROMPT, ServerPackStatus.ENABLED, ServerPackStatus.DISABLED);
   private final ServersPage servers;
   private final @Nullable ServerData before;
   private final ServerData draft = new ServerData("", "", ServerData.Type.OTHER);

   private ServerPage(ServersPage servers, @Nullable ServerData before) {
      super(before == null ? "uranium.server.add" : "uranium.server.edit", before == null ? "manageServer.add.title" : "manageServer.edit.title", servers);
      this.servers = servers;
      this.before = before;
      if (before != null) {
         this.draft.copyFrom(before);
      }
   }

   static ServerPage add(ServersPage servers) {
      return new ServerPage(servers, null);
   }

   static ServerPage edit(ServersPage servers, ServerData server) {
      return new ServerPage(servers, server);
   }

   @Override
   protected Screen vanilla() {
      return new EditServerScreen(this.servers, save -> {
         if (save) {
            this.keep();
         }

         this.onClose();
      }, this.draft);
   }

   @Override
   protected Arrangement content() {
      return new Rows(
         List.of(
            new TextField(
                  "uranium.server.name",
                  Words.of("uranium.server.name", "manageServer.enterName"),
                  this.draft.name,
                  32,
                  defaultName(),
                  TextField::isVisible,
                  name -> this.draft.name = name
               )
               .fullAt(22),
            addressField(this.draft.ip, address -> this.draft.ip = address),
            Make.cycle(
               "uranium.server.packs",
               "manageServer.resourcePack",
               () -> PACKS,
               this.draft::getResourcePackStatus,
               this.draft::setResourcePackStatus,
               ServerPage::nameOf
            ),
            Make.toggle("uranium.server.hide_address", "uranium.server.hide_address", () -> this.minecraft.options.hideServerAddress, on -> {
               this.minecraft.options.hideServerAddress = on;
               this.minecraft.options.save();
            })
         )
      );
   }

   static TextField addressField(String address, Consumer<String> changed) {
      return new TextField(
            "uranium.server.address",
            Words.of("uranium.server.address", "manageServer.enterIp"),
            address,
            128,
            "play.example.com",
            letter -> TextField.isVisible(letter) && letter != 32,
            changed
         )
         .fullAt(40);
   }

   private static String defaultName() {
      return Words.of("uranium.server.name.default", "selectServer.defaultName");
   }

   private static String nameOf(ServerPackStatus status) {
      return switch (status) {
         case PROMPT -> Words.of("uranium.server.packs.prompt", "manageServer.resourcePack.prompt");
         case ENABLED -> Words.of("uranium.server.packs.enabled", "manageServer.resourcePack.enabled");
         case DISABLED -> Words.of("uranium.server.packs.disabled", "manageServer.resourcePack.disabled");
      };
   }

   @Override
   protected List<MenuItem> footer() {
      return List.of(
         new MenuItem("save", Words.of("uranium.server.save", "selectWorld.edit.save"), this::save),
         new MenuItem("cancel", CommonComponents.GUI_CANCEL.getString(), () -> this.goBack())
      );
   }

   private void save() {
      if (!isAddress(this.draft.ip)) {
         this.menu.refuse(whyNot(this.draft.ip));
      } else {
         this.keep();
         this.goBack();
      }
   }

   private void keep() {
      if (this.draft.name.isBlank()) {
         this.draft.name = defaultName();
      }

      if (this.before == null) {
         this.servers.add(this.draft);
      } else {
         this.servers.change(this.before, this.draft);
      }
   }

   static boolean isAddress(String text) {
      return !text.isBlank() && ServerAddress.isValidAddress(text);
   }

   static String whyNot(String text) {
      return text.isBlank() ? Words.ours("uranium.server.address.missing") : Words.of("uranium.server.address.wrong", "disconnect.unknownHost");
   }
}
