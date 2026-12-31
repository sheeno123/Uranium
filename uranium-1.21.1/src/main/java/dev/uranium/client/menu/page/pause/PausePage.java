package dev.uranium.client.menu.page.pause;

import com.mojang.realmsclient.RealmsMainScreen;
import dev.uranium.client.menu.layout.Arrangement;
import dev.uranium.client.menu.layout.Centred;
import dev.uranium.client.menu.page.Page;
import dev.uranium.client.menu.page.Words;
import dev.uranium.client.menu.page.options.VideoPage;
import dev.uranium.client.menu.widget.MenuItem;
import dev.uranium.client.menu.widget.Sound;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.GenericMessageScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.network.chat.Component;

public final class PausePage extends Page {
   private static final int LEAVE_SLOT = 4;

   public PausePage() {
      super("uranium.pause", "menu.paused", null);
   }

   @Override
   protected Screen vanilla() {
      return new PauseScreen(true);
   }

   @Override
   public Component getTitle() {
      return this.minecraft.isLocalServer() && !this.minecraft.getSingleplayerServer().isPublished()
         ? super.getTitle()
         : Component.literal(Words.of("uranium.pause.menu", "menu.game"));
   }

   @Override
   protected Arrangement content() {
      boolean local = this.minecraft.isLocalServer();
      String leave = local ? Words.of("uranium.pause.leave", "menu.returnToMenu") : Words.plain(Component.translatable("menu.disconnect").getString());
      return new Centred(
         List.of(
            new MenuItem("back", Words.of("uranium.pause.back", "menu.returnToGame"), () -> this.goBack()),
            new MenuItem("video", Words.of("uranium.video", "options.video"), () -> this.open(new VideoPage(this))),
            new MenuItem("options", Words.of("uranium.options", "menu.options"), () -> this.open(new OptionsScreen(this, this.minecraft.options))),
            new MenuItem("world", Words.of(local ? "uranium.pause.world" : "uranium.pause.server", "menu.game"), () -> this.open(new WorldPage(this))),
            new MenuItem("leave", leave, this::leave)
         ),
         false,
         LEAVE_SLOT
      );
   }

   @Override
   protected List<MenuItem> footer() {
      return List.of();
   }

   private void leave() {
      this.menu.play(Sound.PRESS);
      this.minecraft.getReportingContext().draftReportHandled(this.minecraft, this, PausePage::leaveWorld, true);
   }

   /** The same as the button in the game's own menu. */
   public static void leaveWorld() {
      Minecraft game = Minecraft.getInstance();
      boolean local = game.isLocalServer();
      boolean realms = game.getCurrentServer() != null && game.getCurrentServer().isRealm();
      game.level.disconnect();
      if (local) {
         game.disconnect(new GenericMessageScreen(Component.translatable("menu.savingLevel")));
      } else {
         game.disconnect();
      }

      TitleScreen title = new TitleScreen();
      game.setScreen(local ? title : (realms ? new RealmsMainScreen(title) : new JoinMultiplayerScreen(title)));
   }

   void isOpenAt(int port) {
      this.menu.focusQuietly("back");
      this.menu.notice(Words.ours("uranium.lan.opened", port));
   }

   @Override
   public void added() {
      boolean fromGame = this.comesFromGame();
      super.added();
      if (fromGame) {
         this.menu.focusQuietly("back");
         if (this.minecraft.isWindowActive()) {
            this.menu.play(Sound.OPEN);
         }
      }
   }

   @Override
   public void onClose() {
      super.onClose();
      this.minecraft.mouseHandler.grabMouse();
   }
}