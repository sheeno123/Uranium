package dev.uranium.client.menu.page.options;

import dev.uranium.client.menu.layout.Arrangement;
import dev.uranium.client.menu.layout.Rows;
import dev.uranium.client.menu.page.Make;
import dev.uranium.client.menu.page.Page;
import dev.uranium.client.menu.page.Words;
import dev.uranium.client.menu.widget.Link;
import dev.uranium.client.menu.widget.Widget;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.client.Options;
import net.minecraft.client.gui.screens.Screen;
import org.jetbrains.annotations.Nullable;

abstract class SettingsPage extends Page {
   protected final Options options;
   protected Settings settings;

   SettingsPage(String title, String gameTitle, @Nullable Screen parent) {
      super(title, gameTitle, parent);
      this.options = this.minecraft.options;
      this.settings = new Settings();
   }

   protected abstract void addRows(List<Widget> var1);

   @Override
   protected Arrangement content() {
      this.settings.finish();
      this.settings = new Settings();
      List<Widget> rows = new ArrayList<>();
      this.addRows(rows);
      return new Rows(rows);
   }

   protected final Link link(String key, String gameKey, Supplier<Screen> screen) {
      return this.link(key, gameKey, () -> "", screen);
   }

   protected final Link link(String key, String gameKey, Supplier<String> summary, Supplier<Screen> screen) {
      return Make.withTip(new Link(key, Words.of(key, gameKey), summary, () -> this.open(screen.get())), key);
   }

   @Override
   protected void beforeFrame(double seconds) {
      this.settings.advance(seconds);
   }

   @Override
   public void removed() {
      super.removed();
      this.settings.finish();
      this.options.save();
   }
}
