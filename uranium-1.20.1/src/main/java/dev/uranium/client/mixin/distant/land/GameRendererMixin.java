package dev.uranium.client.mixin.distant.land;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.uranium.client.distant.DistantLand;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(GameRenderer.class)
abstract class GameRendererMixin {
   @ModifyReturnValue(method = "getDepthFar", at = @At("RETURN"))
   private float uranium$behindTheLand(float far) {
      return DistantLand.depthFar(far);
   }
}