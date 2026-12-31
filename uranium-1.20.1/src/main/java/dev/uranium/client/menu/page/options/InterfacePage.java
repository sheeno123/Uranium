package dev.uranium.client.menu.page.options;

import dev.uranium.client.menu.page.Make;
import dev.uranium.client.menu.page.MenuSettings;
import dev.uranium.client.menu.widget.Widget;
import java.util.List;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.AccessibilityOptionsScreen;
import org.jetbrains.annotations.Nullable;

final class InterfacePage extends SettingsPage {
   InterfacePage(@Nullable Screen parent) {
      super("uranium.interface", "options.accessibility.title", parent);
   }

   @Override
   protected Screen vanilla() {
      return new AccessibilityOptionsScreen(this.parent, this.options);
   }

   @Override
   protected void addRows(List<Widget> rows) {
      rows.add(Make.toggle("uranium.access.animation", "uranium.access.animation", MenuSettings::hasAnimation, MenuSettings::setAnimation));
      rows.add(this.settings.percent("uranium.access.panorama", this.options.panoramaSpeed()));
      rows.add(
         this.settings
            .slider("uranium.access.notifications", this.options.notificationDisplayTime(), Settings.Scale.number(0.5, 10.0, 0.1), times -> times + "x")
      );
      rows.add(this.settings.toggle("uranium.access.logo", this.options.darkMojangStudiosBackground()));
      rows.add(this.settings.toggle("uranium.access.unicode", this.options.forceUnicodeFont()));
   }
}
