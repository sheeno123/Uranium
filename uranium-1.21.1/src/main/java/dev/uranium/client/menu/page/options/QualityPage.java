package dev.uranium.client.menu.page.options;

import dev.uranium.client.distant.Detail;
import dev.uranium.client.distant.DistantLand;
import dev.uranium.client.distant.Range;
import dev.uranium.client.distant.Workload;
import dev.uranium.client.look.Look;
import dev.uranium.client.menu.page.Make;
import dev.uranium.client.menu.page.Words;
import dev.uranium.client.menu.widget.Slider;
import dev.uranium.client.menu.widget.Widget;
import dev.uranium.client.sky.Fog;
import java.util.List;
import net.minecraft.client.AttackIndicatorStatus;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.VideoSettingsScreen;
import net.minecraft.client.resources.language.I18n;

final class QualityPage extends SettingsPage {
   private int mipmaps = this.options.mipmapLevels().get();

   QualityPage(Screen parent) {
      super("uranium.details", "uranium.details", parent);
   }

   @Override
   protected Screen vanilla() {
      return new VideoSettingsScreen(this.parent, this.minecraft, this.options);
   }

   @Override
   protected void addRows(List<Widget> rows) {
      rows.add(
         Make.toggle("uranium.quality.shaders", "uranium.quality.shaders", Look::isOn, Look::turn)
            .lockedBecause(() -> Look.isAvailable() ? "" : Words.ours("uranium.disabled_in_optimizations"))
      );
      rows.add(
         Make.toggle("uranium.quality.distant", "uranium.quality.distant", DistantLand::isOn, DistantLand::turn)
            .lockedBecause(() -> DistantLand.isAvailable() ? "" : Words.ours("uranium.disabled_in_optimizations"))
      );
      rows.add(this.distant("uranium.quality.range", Range.steps(), new DistantSettings.HowFar()));
      rows.add(this.distant("uranium.quality.detail", Detail.steps(), new DistantSettings.HowFine()));
      rows.add(this.distant("uranium.quality.processor", Workload.steps(), new DistantSettings.HowMuchWork()));
      rows.add(this.settings.cycle("uranium.video.clouds", this.options.cloudStatus(), CloudStatus.OFF));
      rows.add(Make.toggle("uranium.quality.haze", "uranium.quality.haze", Fog::isOn, Fog::turn));
      rows.add(Make.toggle("uranium.quality.boss_fog", "uranium.quality.boss_fog", Fog::isBossOn, Fog::turnBoss));
      rows.add(this.settings.toggle("uranium.quality.smooth_lighting", this.options.ambientOcclusion()));
      rows.add(
         this.settings.slider("uranium.quality.mipmaps", this.options.mipmapLevels(), Settings.Scale.whole(this.options.mipmapLevels()), QualityPage::mipmaps)
      );
      rows.add(this.settings.toggle("uranium.video.view_bobbing", this.options.bobView()));
      rows.add(this.settings.cycle("uranium.video.attack_indicator", this.options.attackIndicator(), AttackIndicatorStatus.OFF));
   }

   private Widget distant(String key, int steps, Slider.Setting setting) {
      return Make.withTip(new Slider(key, Words.ours(key), steps - 1, setting), key);
   }

   private static String mipmaps(double levels) {
      return levels == 0.0 ? Make.off() : (levels == 4.0 && Words.areOurs() ? I18n.get("uranium.quality.mipmaps.most") : String.valueOf((int)levels));
   }

   @Override
   public void added() {
      this.mipmaps = this.options.mipmapLevels().get();
      super.added();
   }

   @Override
   public void removed() {
      super.removed();
      int now = this.options.mipmapLevels().get();
      if (now != this.mipmaps) {
         this.minecraft.updateMaxMipLevel(now);
         this.minecraft.delayTextureReload();
      }
   }
}