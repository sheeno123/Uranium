package dev.uranium.client.mixin.core;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.uranium.client.sky.Fog;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LevelRenderer.class)
abstract class LevelRendererMixin {
   @ModifyExpressionValue(
      method = "renderLevel",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/BossHealthOverlay;shouldCreateWorldFog()Z")
   )
   private boolean uranium$noFogFromBosses(boolean fog) {
      return fog && Fog.isBossOn();
   }
}