package dev.uranium.client.menu.page;

import dev.uranium.client.menu.layout.Arrangement;
import dev.uranium.client.menu.layout.Centred;
import dev.uranium.client.menu.widget.MenuItem;
import dev.uranium.client.menu.widget.Sound;
import java.util.List;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.multiplayer.SafetyScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;

final class MainPage extends Page {
   MainPage() {
      super("narrator.screen.title", "narrator.screen.title", null);
   }

   @Override
   protected Arrangement content() {
      MenuItem multiplayer = new MenuItem("multiplayer", Words.of("uranium.main.multiplayer", "menu.multiplayer"), this::multiplayer);
      multiplayer.withTip(Online.whyNot());
      return new Centred(
         List.of(
            new MenuItem("singleplayer", Words.of("uranium.main.singleplayer", "menu.singleplayer"), () -> this.open(new SelectWorldScreen(this))),
            multiplayer,
            new MenuItem("options", Words.of("uranium.main.options", "menu.options"), () -> this.open(new OptionsScreen(this, this.minecraft.options))),
            new MenuItem("quit", Words.of("uranium.main.quit", "menu.quit"), this::quit)
         ),
         true
      );
   }

   @Override
   protected List<MenuItem> footer() {
      return List.of();
   }

   @Override
   protected boolean hasLogo() {
      return true;
   }

   @Override
   protected Screen vanilla() {
      return new TitleScreen();
   }

   private void multiplayer() {
      if (!this.minecraft.allowsMultiplayer()) {
         this.menu.refuse(Online.whyNot());
      } else {
         this.open(this.minecraft.options.skipMultiplayerWarning ? new JoinMultiplayerScreen(this) : new SafetyScreen(this));
      }
   }

   private void quit() {
      this.menu.play(Sound.PRESS);
      this.minecraft.getReportingContext().draftReportHandled(this.minecraft, this, this.minecraft::stop, true);
   }

   @Override
   public boolean shouldCloseOnEsc() {
      return false;
   }

   @Override
   public boolean isPauseScreen() {
      return false;
   }
}
