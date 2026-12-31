package dev.uranium.client.menu.page.options;

import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

final class PlainOptimizationsScreen extends OptionsSubScreen {
   private static final int RED = 0xDF5050;
   private String notice = Optimizations.needsRestart() ? Component.translatable("uranium.optimizations.restart").getString() : "";

   PlainOptimizationsScreen(Screen parent, Options options) {
      super(parent, options, Component.translatable("uranium.optimizations"));
   }

   @Override
   protected void addOptions() {
      this.list
         .addSmall(
            Optimizations.all()
               .stream()
               .map(
                  module -> OptionInstance.createBoolean(
                     module.name(),
                     OptionInstance.cachedConstantTooltip(Component.literal(Optimizations.describe(module))),
                     Optimizations.isWanted(module),
                     on -> this.notice = Optimizations.choose(module, on)
                  )
               )
               .toArray(OptionInstance[]::new)
         );
   }

   @Override
   public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
      super.render(graphics, mouseX, mouseY, partialTick);
      graphics.drawCenteredString(this.font, this.notice, this.width / 2, 22, RED);
   }
}