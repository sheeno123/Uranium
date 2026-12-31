package dev.uranium.client.mixin.distant.land;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.uranium.client.distant.DistantLand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** Sodium asks the option itself, so what OptionsMixin says does not reach it, and new chunks would come out of the fog in front of distant land. */
@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.chunk.UniformBufferManager", remap = false)
abstract class SodiumFadeMixin {
   @ModifyExpressionValue(method = "update", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/OptionInstance;get()Ljava/lang/Object;", ordinal = 0))
   private Object uranium$dontFade(Object seconds) {
      return DistantLand.isShown() ? (Object)0.0 : seconds;
   }
}
