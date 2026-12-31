package dev.uranium.client.menu.page.loading;

import dev.uranium.client.menu.data.ServerStep;
import dev.uranium.client.menu.page.Buttons;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.jetbrains.annotations.Nullable;

/** What the game's own screen knows about joining a server. */
final class Connecting implements LoadingPage.Source {
   private final ConnectScreen original;
   private ServerStep last = ServerStep.FINDING;

   private Connecting(ConnectScreen original) {
      this.original = original;
   }

   static LoadingPage page(ConnectScreen original) {
      return new LoadingPage(new Connecting(original), false, false, () -> Buttons.press(original, "gui.cancel"), () -> original);
   }

   @Override
   public String name() {
      return Destination.name();
   }

   private @Nullable ServerStep step() {
      String key = this.original.status.getContents() instanceof TranslatableContents text ? text.getKey() : "";
      ServerStep step = ServerStep.of(key, this.original.connection != null);
      if (step != null) {
         this.last = step;
      }

      return step;
   }

   @Override
   public double fraction() {
      this.step();
      return this.last.fraction();
   }

   @Override
   public String status() {
      ServerStep step = this.step();
      return step == null ? this.original.status.getString() : LoadingPage.wordsFor(step);
   }

   @Override
   public void everyTick() {
      this.original.tick();
   }
}