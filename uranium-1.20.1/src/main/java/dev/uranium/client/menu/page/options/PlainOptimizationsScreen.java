package dev.uranium.client.menu.page.options;

import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.OptionsList;
import net.minecraft.client.gui.screens.OptionsSubScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

final class PlainOptimizationsScreen extends OptionsSubScreen {
   private static final int RED = 0xDF5050;
   private OptionsList list;
   private String notice = Optimizations.needsRestart() ? Component.translatable("uranium.optimizations.restart").getString() : "";

   PlainOptimizationsScreen(Screen parent, Options options) {
      super(parent, options, Component.translatable("uranium.optimizations"));
   }

   @Override
   protected void init() {
      this.list = new OptionsList(this.minecraft, this.width, this.height, 32, this.height - 32, 25);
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
      this.addWidget(this.list);
      this.addRenderableWidget(
         Button.builder(CommonComponents.GUI_DONE, button -> this.onClose()).bounds(this.width / 2 - 100, this.height - 27, 200, 20).build()
      );
   }

   @Override
   public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
      this.basicListRender(graphics, this.list, mouseX, mouseY, partialTick);
      graphics.drawCenteredString(this.font, this.notice, this.width / 2, 18, RED);
   }
}