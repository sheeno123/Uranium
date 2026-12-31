package dev.uranium.selftest.mixin;

import dev.uranium.loader.Frames;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
abstract class FrameMixin {
   @Inject(method = "render", at = @At("RETURN"))
   private void selftest$drawn(CallbackInfo info) {
      Frames.drawn();
   }
}
