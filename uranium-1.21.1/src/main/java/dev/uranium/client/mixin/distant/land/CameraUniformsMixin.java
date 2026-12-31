package dev.uranium.client.mixin.distant.land;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.uranium.client.distant.DistantLand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** Shader packs let everything disappear in fog up to here. */
@Pseudo
@Mixin(targets = "net.irisshaders.iris.uniforms.CameraUniforms", remap = false)
abstract class CameraUniformsMixin {
   @ModifyReturnValue(method = "getRenderDistanceInBlocks", at = @At("RETURN"), require = 0)
   private static int uranium$untilTheEndOfTheLand(int blocks) {
      return DistantLand.sight(blocks);
   }
}