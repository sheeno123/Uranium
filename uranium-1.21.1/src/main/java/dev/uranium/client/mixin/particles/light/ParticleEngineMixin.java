package dev.uranium.client.mixin.particles.light;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.uranium.client.particle.ParticleLight;
import net.minecraft.client.Camera;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.culling.Frustum;
import java.util.function.Predicate;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(ParticleEngine.class)
abstract class ParticleEngineMixin {
   @WrapMethod(
      method = "render(Lnet/minecraft/client/renderer/LightTexture;Lnet/minecraft/client/Camera;FLnet/minecraft/client/renderer/culling/Frustum;Ljava/util/function/Predicate;)V"
   )
   private void uranium$shareLight(
      LightTexture light, Camera camera, float partialTick, Frustum frustum, Predicate<ParticleRenderType> types, Operation<Void> original
   ) {
      ParticleLight.begin();

      try {
         original.call(light, camera, partialTick, frustum, types);
      } finally {
         ParticleLight.end();
      }
   }
}
