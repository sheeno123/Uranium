package dev.uranium.loader.mixin;

import dev.uranium.client.UraniumClient;
import dev.uranium.loader.ViewportEvent;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.FogRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FogRenderer.class)
abstract class FogRendererMixin {
   @Inject(method = "setupFog", at = @At("RETURN"))
   private static void uranium$moveFog(Camera camera, FogRenderer.FogMode mode, float far, boolean foggy, float partialTick, CallbackInfo info) {
      UraniumClient.fog(new ViewportEvent.RenderFog(camera, mode));
   }
}
