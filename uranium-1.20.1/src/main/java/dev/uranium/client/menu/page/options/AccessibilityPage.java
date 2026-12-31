package dev.uranium.client.menu.page.options;

import dev.uranium.client.menu.page.Make;
import dev.uranium.client.menu.page.Words;
import dev.uranium.client.menu.widget.Link;
import dev.uranium.client.menu.widget.Widget;
import java.util.List;
import net.minecraft.client.NarratorStatus;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.AccessibilityOptionsScreen;
import net.minecraft.client.resources.language.I18n;
import org.jetbrains.annotations.Nullable;

public final class AccessibilityPage extends SettingsPage {
   private static final String CONTRAST_PACK = "high_contrast";

   public AccessibilityPage(@Nullable Screen parent) {
      super("uranium.access", "options.accessibility.title", parent);
   }

   @Override
   protected Screen vanilla() {
      return new AccessibilityOptionsScreen(this.parent, this.options);
   }

   @Override
   protected void addRows(List<Widget> rows) {
      OptionInstance<NarratorStatus> narrator = this.options.narrator();
      rows.add(this.settings.cycle("uranium.access.narrator", narrator, NarratorStatus.OFF, () -> Settings.valuesOf(narrator), this::narrator));
      rows.add(this.settings.toggle("uranium.access.subtitles", this.options.showSubtitles()));
      rows.add(
         this.settings
            .toggle("uranium.access.contrast", this.options.highContrast())
            .lockedBecause(
               () -> this.minecraft.getResourcePackRepository().getAvailableIds().contains("high_contrast")
                  ? ""
                  : I18n.get("options.accessibility.high_contrast.error.tooltip")
            )
      );
      rows.add(this.settings.toggle("uranium.access.lightning", this.options.hideLightningFlash()));
      rows.add(this.settings.percent("uranium.access.fov_effects", this.options.fovEffectScale()));
      rows.add(this.settings.percent("uranium.access.distortion", this.options.screenEffectScale()));
      rows.add(this.settings.percent("uranium.access.damage_tilt", this.options.damageTiltStrength()));
      rows.add(this.settings.percent("uranium.access.glint_speed", this.options.glintSpeed()));
      rows.add(this.settings.percent("uranium.access.glint_strength", this.options.glintStrength()));
      rows.add(this.settings.percent("uranium.access.darkness", this.options.darknessEffectScale()));
      rows.add(
         new Link(
            "uranium.access.guide",
            Words.of("uranium.access.guide", "options.accessibility.link"),
            () -> ConfirmLinkScreen.confirmLinkNow("https://aka.ms/MinecraftJavaAccessibility", this, true)
         )
      );
   }

   private String narrator(NarratorStatus status) {
      if (Words.areOurs() && this.minecraft.getNarrator().isActive()) {
         return switch (status) {
            case OFF -> Make.off();
            case ALL -> I18n.get("uranium.access.narrator.all");
            case CHAT -> I18n.get("uranium.access.narrator.chat");
            case SYSTEM -> I18n.get("uranium.access.narrator.system");
         };
      } else {
         return Settings.gameText(this.options.narrator(), status);
      }
   }
}
