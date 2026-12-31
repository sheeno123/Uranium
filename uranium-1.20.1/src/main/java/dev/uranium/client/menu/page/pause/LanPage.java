package dev.uranium.client.menu.page.pause;

import dev.uranium.client.menu.data.LanPort;
import dev.uranium.client.menu.layout.Arrangement;
import dev.uranium.client.menu.layout.Rows;
import dev.uranium.client.menu.page.Make;
import dev.uranium.client.menu.page.Page;
import dev.uranium.client.menu.page.Words;
import dev.uranium.client.menu.widget.MenuItem;
import dev.uranium.client.menu.widget.Sound;
import dev.uranium.client.menu.widget.TextField;
import java.util.List;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.ShareToLanScreen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.commands.PublishCommand;
import net.minecraft.util.HttpUtil;
import net.minecraft.world.level.GameType;

final class LanPage extends Page {
   private final PausePage pause;
   private final IntegratedServer server = this.minecraft.getSingleplayerServer();
   private GameType mode = this.server.getDefaultGameType();
   private boolean commands = this.server.getWorldData().getAllowCommands();
   private String port = "";

   LanPage(Screen parent, PausePage pause) {
      super("uranium.lan", "lanServer.title", parent);
      this.pause = pause;
   }

   @Override
   protected Screen vanilla() {
      return new ShareToLanScreen(this.parent);
   }

   @Override
   protected Arrangement content() {
      return new Rows(
         List.of(
            Make.cycle(
               "uranium.lan.mode",
               "selectWorld.gameMode",
               () -> List.of(GameType.values()),
               () -> this.mode,
               mode -> this.mode = mode,
               mode -> mode.getShortDisplayName().getString()
            ),
            Make.toggle("uranium.lan.commands", "selectWorld.allowCommands", () -> this.commands, on -> this.commands = on),
            new TextField(
               "uranium.lan.port",
               Words.of("uranium.lan.port", "lanServer.port"),
               this.port,
               5,
               Words.areOurs() ? Words.ours("uranium.lan.port.random") : "",
               LanPort::isDigit,
               port -> this.port = port
            )
         )
      );
   }

   @Override
   protected List<MenuItem> footer() {
      return List.of(
         new MenuItem("start", Words.of("uranium.lan.start", "lanServer.start"), this::start),
         new MenuItem("cancel", CommonComponents.GUI_CANCEL.getString(), () -> this.goBack())
      );
   }

   private void start() {
      int port = this.port.isEmpty() ? HttpUtil.getAvailablePort() : LanPort.parse(this.port);
      if (port < 0) {
         this.menu.refuse(Words.ours("uranium.lan.port.wrong"));
      } else if (!HttpUtil.isPortAvailable(port)) {
         this.menu.refuse(Words.ours("uranium.lan.port.taken"));
      } else if (!this.server.publishServer(this.mode, this.commands, port)) {
         this.menu.refuse(I18n.get("commands.publish.failed"));
      } else {
         Component message = PublishCommand.getSuccessMessage(port);
         this.minecraft.gui.getChat().addMessage(message);
         this.minecraft.getNarrator().sayNow(message);
         this.minecraft.updateTitle();
         this.menu.play(Sound.PRESS);
         this.minecraft.setScreen(this.pause);
         this.pause.isOpenAt(port);
      }
   }
}