package dev.uranium.client.mixin.particles.light;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.uranium.client.particle.ParticleLight;
import net.minecraft.client.Camera;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.renderer.LightTexture;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(ParticleEngine.class)
abstract class ParticleEngineMixin {
   @WrapMethod(method = "render")
   private void uranium$shareLight(LightTexture light, Camera camera, float partialTick, Operation<Void> original) {
      ParticleLight.begin();

      try {
         original.call(light, camera, partialTick);
      } finally {
         ParticleLight.end();
      }
   }
}
