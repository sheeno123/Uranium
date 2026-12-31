package dev.uranium.client.menu.page.options;

import dev.uranium.client.menu.layout.Arrangement;
import dev.uranium.client.menu.layout.Rows;
import dev.uranium.client.menu.page.Words;
import dev.uranium.client.menu.page.skin.SkinPage;
import dev.uranium.client.menu.page.skin.Wardrobe;
import dev.uranium.client.menu.widget.Link;
import dev.uranium.client.menu.widget.Widget;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.screens.Screen;
import net.neoforged.neoforge.client.gui.ModListScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.packs.PackSelectionScreen;
import net.minecraft.client.resources.language.LanguageInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import javax.annotation.Nullable;

public final class OptionsPage extends SettingsPage {
   public OptionsPage(@Nullable Screen parent) {
      super("uranium.options", "options.title", parent);
   }

   @Override
   protected Screen vanilla() {
      return new OptionsScreen(this.parent, this.options);
   }

   @Override
   protected Arrangement content() {
      this.settings.finish();
      this.settings = new Settings();
      List<Widget> rows = new ArrayList<>();
      this.addRows(rows);
      return new Rows(rows, true);
   }

   @Override
   protected void addRows(List<Widget> rows) {
      rows.add(this.settings.slider("uranium.options.fov", this.options.fov(), Settings.Scale.whole(this.options.fov())));
      rows.add(
         this.link(
            "uranium.options.video",
            "options.video",
            () -> Settings.counted("uranium.video.chunks", this.options.renderDistance()).apply(this.options.renderDistance().get().intValue()),
            () -> new VideoPage(this)
         )
      );
      rows.add(this.link("uranium.controls.keys", "controls.keybinds", () -> new KeysPage(this)));
      rows.add(this.link("uranium.options.packs", "options.resourcepack", this::activePacks, this::packs));
      rows.add(
         this.link(
            "uranium.options.sounds",
            "options.sounds",
            () -> Settings.percentOrOff(this.options.getSoundSourceOptionInstance(SoundSource.MASTER).get() * 100.0),
            () -> new SoundPage(this)
         )
      );
      rows.add(
         this.link(
            "uranium.options.controls", "options.controls", () -> Settings.percent(this.options.sensitivity().get() * 200.0), () -> new ControlsPage(this)
         )
      );
      rows.add(this.link("uranium.options.chat", "options.chat", () -> Settings.textOf(this.options.chatVisibility()), () -> new ChatPage(this)));
      rows.add(this.link("uranium.options.skin", "options.skinCustomisation", Wardrobe::skinName, () -> new SkinPage(this)));
      rows.add(this.link("uranium.options.accessibility", "options.accessibility", () -> new AccessibilityPage(this)));
      rows.add(this.link("uranium.options.language", "options.language", this::language, () -> new LanguagePage(this)));
      rows.add(this.link("uranium.options.more", "createWorld.tab.more.title", () -> new MorePage(this)));
      rows.add(this.link("uranium.options.mods", "fml.menu.mods", () -> new ModListScreen(this)));
   }

   private String activePacks() {
      int active = (int)this.minecraft.getResourcePackRepository().getSelectedPacks().stream().filter(pack -> !pack.isRequired()).count();
      return Words.areOurs() ? Words.ours("uranium.options.packs.active", active) : String.valueOf(active);
   }

   private Screen packs() {
      return new PackSelectionScreen(this.minecraft.getResourcePackRepository(), packs -> {
         this.options.updateResourcePacks(packs);
         this.minecraft.setScreen(this);
      }, this.minecraft.getResourcePackDirectory(), Component.translatable("resourcePack.title"));
   }

   private String language() {
      LanguageInfo language = this.minecraft.getLanguageManager().getLanguage(this.minecraft.getLanguageManager().getSelected());
      return language == null ? "" : language.toComponent().getString();
   }
}
