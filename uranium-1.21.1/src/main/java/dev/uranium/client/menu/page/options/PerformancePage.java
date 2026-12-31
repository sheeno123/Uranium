package dev.uranium.client.menu.page.options;

import dev.uranium.client.menu.page.Make;
import dev.uranium.client.menu.page.Words;
import dev.uranium.client.menu.widget.Cycle;
import dev.uranium.client.menu.widget.Widget;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.PrioritizeChunkUpdates;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.VideoSettingsScreen;

final class PerformancePage extends SettingsPage {
   PerformancePage(Screen parent) {
      super("uranium.performance", "uranium.performance", parent);
   }

   @Override
   protected Screen vanilla() {
      return new VideoSettingsScreen(this.parent, this.minecraft, this.options);
   }

   private static Presets presets() {
      Options options = Minecraft.getInstance().options;
      return new Presets(
         List.of(
            part(options.prioritizeChunkUpdates(), PrioritizeChunkUpdates.NONE, PrioritizeChunkUpdates.PLAYER_AFFECTED, PrioritizeChunkUpdates.NEARBY),
            part(options.entityDistanceScaling(), 0.75, 1.0, 2.0),
            part(options.biomeBlendRadius(), 0, 2, 5),
            part(options.particles(), ParticleStatus.MINIMAL, ParticleStatus.DECREASED, ParticleStatus.ALL),
            part(options.entityShadows(), false, true, true)
         ),
         3
      );
   }

   @SafeVarargs
   private static <T> Presets.Part<T> part(OptionInstance<T> option, T... values) {
      return new Presets.Part<>(option::get, option::set, List.of(values));
   }

   static String presetName() {
      return switch (presets().current()) {
         case 0 -> Words.of("uranium.performance.preset.fps", "options.graphics.fast");
         case 1 -> Words.of("uranium.performance.preset.balanced", "options.graphics.fancy");
         case 2 -> Words.of("uranium.performance.preset.quality", "options.graphics.fabulous");
         default -> Words.ours("uranium.performance.preset.custom");
      };
   }

   private Cycle preset() {
      return Make.withTip(new Cycle("uranium.performance.preset", Words.ours("uranium.performance.preset"), new Cycle.Setting() {
         @Override
         public String text() {
            return PerformancePage.presetName();
         }

         @Override
         public boolean isOff() {
            return false;
         }

         @Override
         public void step(int direction) {
            PerformancePage.this.settings.finish();
            PerformancePage.presets().step(direction);
            PerformancePage.this.options.save();
         }
      }), "uranium.performance.preset");
   }

   @Override
   protected void addRows(List<Widget> rows) {
      rows.add(this.settings.cycle("uranium.performance.chunk_updates", this.options.prioritizeChunkUpdates()));
      rows.add(
         this.settings
            .slider(
               "uranium.performance.entity_distance",
               this.options.entityDistanceScaling(),
               Settings.Scale.number(0.5, 5.0, 0.25),
               times -> Settings.percent(times * 100.0)
            )
      );
      rows.add(
         this.settings
            .slider(
               "uranium.performance.biome_blend",
               this.options.biomeBlendRadius(),
               Settings.Scale.whole(this.options.biomeBlendRadius()),
               PerformancePage::biomeBlend
            )
      );
      rows.add(this.settings.cycle("uranium.performance.particles", this.options.particles()));
      rows.add(this.settings.toggle("uranium.performance.entity_shadows", this.options.entityShadows()));
      rows.add(this.preset());
   }

   private static String biomeBlend(double radius) {
      int width = 2 * (int)radius + 1;
      return width == 1 ? Make.off() : width + "x" + width;
   }
}