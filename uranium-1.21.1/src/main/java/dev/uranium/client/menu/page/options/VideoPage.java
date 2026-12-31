package dev.uranium.client.menu.page.options;

import dev.uranium.Uranium;
import dev.uranium.client.menu.page.Make;
import dev.uranium.client.menu.page.MenuStyle;
import dev.uranium.client.menu.page.Swap;
import dev.uranium.client.menu.page.Words;
import dev.uranium.client.menu.widget.Slider;
import dev.uranium.client.menu.widget.Widget;
import dev.uranium.client.view.Fullbright;
import dev.uranium.client.view.GuiSize;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.VideoSettingsScreen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.neoforged.fml.ModList;
import javax.annotation.Nullable;

public final class VideoPage extends SettingsPage {
   private static final int UNLIMITED = 260;

   public VideoPage(@Nullable Screen parent) {
      super("uranium.video", "options.videoTitle", parent);
   }

   @Override
   protected Screen vanilla() {
      return new VideoSettingsScreen(this.parent, this.minecraft, this.options);
   }

   @Override
   protected void addRows(List<Widget> rows) {
      rows.add(
         this.settings
            .slider(
               "uranium.video.render_distance",
               this.options.renderDistance(),
               Settings.Scale.whole(this.options.renderDistance()),
               Settings.counted("uranium.video.chunks", this.options.renderDistance())
            )
      );
      rows.add(
         this.settings
            .slider(
               "uranium.video.simulation_distance",
               this.options.simulationDistance(),
               Settings.Scale.whole(this.options.simulationDistance()),
               Settings.counted("uranium.video.chunks", this.options.simulationDistance())
            )
      );
      rows.add(
         this.settings
            .slider(
               "uranium.video.framerate",
               this.options.framerateLimit(),
               Settings.Scale.whole(10, UNLIMITED, 10),
               frames -> frames < UNLIMITED
                  ? Settings.counted("uranium.video.fps", this.options.framerateLimit()).apply(frames)
                  : Words.afterColon(Settings.gameText(this.options.framerateLimit(), UNLIMITED))
            )
      );
      rows.add(this.settings.slider("uranium.video.brightness", this.options.gamma(), Settings.Scale.percent(5), VideoPage::brightness));
      rows.add(
         Make.toggle("uranium.video.fullbright", "uranium.video.fullbright", Fullbright::isOn, Fullbright::turn)
            .lockedBecause(() -> Fullbright.isAvailable() ? "" : Words.ours("uranium.disabled_in_optimizations"))
      );
      rows.add(this.guiSize());
      rows.add(this.settings.cycle("uranium.video.graphics", this.options.graphicsMode()));
      rows.add(this.settings.toggle("uranium.video.vsync", this.options.enableVsync()));
      rows.add(this.settings.toggle("uranium.video.fullscreen", this.options.fullscreen()));
      rows.add(
         Make.cycle(
            "uranium.video.style",
            "uranium.video.style",
            () -> List.of(true, false),
            MenuStyle::isUraniumChosen,
            uranium -> Swap.changeStyle(uranium, this.parent),
            uranium -> Words.ours(uranium ? "uranium.video.style.uranium" : "uranium.video.style.minecraft")
         )
      );
      rows.add(this.link("uranium.video.details", "uranium.video.details", () -> new QualityPage(this)));
      rows.add(this.link("uranium.video.performance", "uranium.video.performance", PerformancePage::presetName, () -> new PerformancePage(this)));
      rows.add(this.link("uranium.performance.optimizations", "uranium.performance.optimizations", Optimizations::summary, () -> new OptimizationsPage(this)));
      rows.add(this.link("uranium.quality.more", "options.videoTitle", this::gameSettings));
   }

   /** VulkanMod keeps its settings on a screen of its own. */
   private Screen gameSettings() {
      return ModList.get().isLoaded("vulkanmod") ? vulkanSettings(this) : Swap.original(new VideoSettingsScreen(this, this.minecraft, this.options));
   }

   private static Screen vulkanSettings(Screen parent) {
      try {
         return (Screen)Class.forName("net.vulkanmod.config.gui.VOptionScreen")
            .getConstructor(Component.class, Screen.class)
            .newInstance(Component.translatable("options.video"), parent);
      } catch (ReflectiveOperationException e) {
         Uranium.LOGGER.error("Could not open the settings of VulkanMod", e);
         return Swap.original(new VideoSettingsScreen(parent, Minecraft.getInstance(), Minecraft.getInstance().options));
      }
   }

   private Widget guiSize() {
      if (!GuiSize.isAvailable()) {
         return this.settings.cycle("uranium.video.gui_scale", this.options.guiScale());
      }

      GuiSizeSlider size = new GuiSizeSlider();
      return Make.withTip(
         new Slider("uranium.video.gui_scale", Words.of("uranium.video.gui_scale", "options.guiScale"), size.steps(), size), "uranium.video.gui_scale"
      );
   }

   private static String brightness(double percent) {
      return percent < 0.5 ? I18n.get("options.gamma.min") : (percent > 99.5 ? I18n.get("options.gamma.max") : Settings.percent(percent));
   }

   @Override
   public void removed() {
      GuiSize.save();
      super.removed();
   }
}