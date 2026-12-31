package dev.uranium.client.mixin.menus.replace_vanilla_screens;

import dev.uranium.client.menu.page.Swap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(Minecraft.class)
abstract class MinecraftMixin {
   @ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true)
   private @Nullable Screen uranium$openOurPage(@Nullable Screen screen) {
      return Swap.instead(screen);
   }
}