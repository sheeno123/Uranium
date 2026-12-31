package dev.uranium.client.mixin.menus.hidden_world;

import dev.uranium.client.menu.page.Backdrop;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(GameRenderer.class)
abstract class GameRendererMixin {
   @ModifyVariable(method = "render", at = @At("HEAD"), argsOnly = true)
   private boolean uranium$onlyDrawWhatCanBeSeen(boolean withWorld) {
      return withWorld && !Backdrop.hidesWorld();
   }
}