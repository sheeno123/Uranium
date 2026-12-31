package dev.uranium.client.menu.page.dialogs;

import dev.uranium.client.menu.layout.Arrangement;
import dev.uranium.client.menu.layout.Message;
import dev.uranium.client.menu.layout.Middle;
import dev.uranium.client.menu.page.Menus;
import dev.uranium.client.menu.page.Page;
import dev.uranium.client.menu.page.Words;
import dev.uranium.client.menu.page.loading.Destination;
import dev.uranium.client.menu.widget.LoadingView;
import dev.uranium.client.menu.widget.MenuItem;
import dev.uranium.client.menu.widget.MessageText;
import java.util.List;
import java.util.Set;
import net.minecraft.client.gui.screens.GenericDirtMessageScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;

public final class MessagePage extends Page {
   private static final Set<String> BEFORE_LOADING = Set.of("selectWorld.data_read", "selectWorld.resource_load", "createWorld.preparing");
   private final Screen original;
   private final boolean loading;

   private MessagePage(Screen original) {
      super(original.getTitle(), null);
      this.original = original;
      this.loading = !Destination.name().isEmpty()
         && original.getTitle().getContents() instanceof TranslatableContents text
         && BEFORE_LOADING.contains(text.getKey());
   }

   public static Screen instead(Screen screen) {
      return new MessagePage(screen);
   }

   public static boolean isMessage(Screen screen) {
      return Menus.areReady() && screen.getClass() == GenericDirtMessageScreen.class;
   }

   public boolean isLoading() {
      return this.loading;
   }

   @Override
   protected boolean isBeforeWorld() {
      return false;
   }

   @Override
   protected Screen vanilla() {
      return this.original;
   }

   @Override
   protected String heading() {
      if (this.loading) {
         return Words.large(Words.of("uranium.loading.world", "multiplayer.downloadingTerrain"));
      }

      return "";
   }

   @Override
   protected Arrangement content() {
      String title = this.getTitle().getString();
      if (this.loading) {
         return new Middle(new LoadingView(new MessagePage.NotYet(Destination.name(), Words.plain(title)), true));
      } else {
         return new Message(new MessageText(title, ""), List.of());
      }
   }

   @Override
   protected List<MenuItem> footer() {
      return List.of();
   }

   @Override
   public void added() {
      super.added();
      this.menu.settle();
   }

   @Override
   protected void repositionElements() {
      super.repositionElements();
      this.rebuild();
   }

   @Override
   public void tick() {
      this.original.tick();
   }

   @Override
   public boolean shouldCloseOnEsc() {
      return false;
   }

   @Override
   public Component getNarrationMessage() {
      return this.original.getNarrationMessage();
   }

   private record NotYet(String name, String status) implements LoadingView.Progress {
      @Override
      public double fraction() {
         return 0.0;
      }

      @Override
      public boolean isDone() {
         return false;
      }
   }
}
