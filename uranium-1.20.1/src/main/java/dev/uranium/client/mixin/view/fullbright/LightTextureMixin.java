package dev.uranium.client.mixin.view.fullbright;

import dev.uranium.client.view.Fullbright;
import net.minecraft.client.renderer.LightTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(LightTexture.class)
abstract class LightTextureMixin {
   @ModifyArg(
      method = "updateLightTexture",
      at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/platform/NativeImage;setPixelRGBA(III)V"),
      index = 2
   )
   private int uranium$lightEverything(int color) {
      return Fullbright.isOn() ? 0xFFFFFFFF : color;
   }
}
