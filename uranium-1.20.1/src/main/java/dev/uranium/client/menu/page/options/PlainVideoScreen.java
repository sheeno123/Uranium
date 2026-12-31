package dev.uranium.client.menu.page.options;

import dev.uranium.client.distant.Detail;
import dev.uranium.client.distant.DistantLand;
import dev.uranium.client.distant.Range;
import dev.uranium.client.distant.Workload;
import dev.uranium.client.look.Look;
import dev.uranium.client.menu.page.MenuStyle;
import dev.uranium.client.menu.page.Swap;
import dev.uranium.client.menu.page.Words;
import dev.uranium.client.menu.widget.Slider;
import dev.uranium.client.sky.Fog;
import dev.uranium.client.view.Fullbright;
import dev.uranium.client.view.GuiSize;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntFunction;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.OptionInstance.IntRange;
import net.minecraft.client.OptionInstance.TooltipSupplier;
import net.minecraft.client.Options;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.OptionsList;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.OptionsSubScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/** Uranium's settings for those who keep Minecraft's own menus. */
public final class PlainVideoScreen extends OptionsSubScreen {
   private OptionsList list;

   public PlainVideoScreen(@Nullable Screen parent, Options options) {
      super(parent, options, Component.translatable("uranium.settings"));
   }

   @Override
   protected void init() {
      List<OptionInstance<?>> rows = new ArrayList<>();
      rows.add(toggle("uranium.quality.haze", Fog.isOn(), Fog::turn));
      rows.add(toggle("uranium.quality.boss_fog", Fog.isBossOn(), Fog::turnBoss));
      if (Look.isAvailable()) {
         rows.add(toggle("uranium.quality.shaders", Look.isOn(), Look::turn));
      }

      if (DistantLand.isAvailable()) {
         rows.add(toggle("uranium.quality.distant", DistantLand.isOn(), DistantLand::turn));
         rows.add(slider("uranium.quality.range", Range.steps() - 1, new DistantSettings.HowFar()));
         rows.add(slider("uranium.quality.detail", Detail.steps() - 1, new DistantSettings.HowFine()));
         rows.add(slider("uranium.quality.processor", Workload.steps() - 1, new DistantSettings.HowMuchWork()));
      }

      if (Fullbright.isAvailable()) {
         rows.add(toggle("uranium.video.fullbright", Fullbright.isOn(), Fullbright::turn));
      }

      if (GuiSize.isAvailable()) {
         rows.add(guiSize());
      }

      this.list = new OptionsList(this.minecraft, this.width, this.height, 32, this.height - 56, 25);
      this.list.addSmall(rows.toArray(OptionInstance[]::new));
      this.addWidget(this.list);
      int left = this.width / 2 - 155;
      Component optimizations = CommonComponents.optionNameValue(Component.translatable("uranium.performance.optimizations"), Component.literal(Optimizations.summary()));
      this.addRenderableWidget(
         Button.builder(optimizations, button -> this.minecraft.setScreen(new PlainOptimizationsScreen(this, this.options)))
            .bounds(left, this.height - 50, 150, 20)
            .tooltip(Tooltip.create(Component.translatable("uranium.settings.optimizations.tip")))
            .build()
      );
      this.addRenderableWidget(this.styleButton(left + 160, this.height - 50));
      this.addRenderableWidget(
         Button.builder(CommonComponents.GUI_DONE, button -> this.onClose()).bounds(this.width / 2 - 100, this.height - 27, 200, 20).build()
      );
   }

   private Button styleButton(int x, int y) {
      Component style = Component.translatable(MenuStyle.isUraniumChosen() ? "uranium.video.style.uranium" : "uranium.video.style.minecraft");
      Button button = Button.builder(
            CommonComponents.optionNameValue(Component.translatable("uranium.video.style"), style),
            pressed -> Swap.changeStyle(!MenuStyle.isUraniumChosen(), this.lastScreen)
         )
         .bounds(x, y, 150, 20)
         .build();
      button.active = MenuStyle.canBeUranium();
      button.setTooltip(
         Tooltip.create(
            !button.active
               ? Component.literal(Optimizations.whyOff("menus.replace_vanilla_screens"))
               : Component.translatable(MenuStyle.needsRestart() ? "uranium.optimizations.restart" : "uranium.video.style.tip")
         )
      );
      return button;
   }

   private static <T> TooltipSupplier<T> tip(String key) {
      return Language.getInstance().has(key + ".tip") ? OptionInstance.cachedConstantTooltip(Component.translatable(key + ".tip")) : OptionInstance.noTooltip();
   }

   private static OptionInstance<Boolean> toggle(String key, boolean now, Consumer<Boolean> turn) {
      return OptionInstance.createBoolean(key, tip(key), now, turn);
   }

   private static OptionInstance<Integer> slider(String key, int last, Slider.Setting setting) {
      return slider(key, last, (int)Math.round(setting.fraction() * last), place -> setting.set((double)place / last), place -> setting.text());
   }

   private static OptionInstance<Integer> guiSize() {
      GuiSizeSlider size = new GuiSizeSlider();
      int last = size.steps();
      String auto = Component.translatable("options.guiScale.auto").getString();
      return slider(
         Words.areOurs() ? "uranium.video.gui_scale" : "options.guiScale",
         last,
         (int)Math.round(size.fraction() * last),
         place -> size.set((double)place / last),
         place -> size.textOf(size.at((double)place / last), auto)
      );
   }

   private static OptionInstance<Integer> slider(String key, int last, int now, Consumer<Integer> choose, IntFunction<String> text) {
      return new OptionInstance<>(
         key, tip(key), (caption, place) -> Options.genericValueLabel(caption, Component.literal(text.apply(place))), new IntRange(0, last), now, choose
      );
   }

   @Override
   public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
      this.basicListRender(graphics, this.list, mouseX, mouseY, partialTick);
   }

   @Override
   public void removed() {
      super.removed();
      GuiSize.save();
   }
}