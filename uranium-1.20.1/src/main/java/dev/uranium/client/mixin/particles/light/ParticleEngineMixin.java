package dev.uranium.client.mixin.particles.light;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.uranium.client.particle.ParticleLight;
import net.minecraft.client.Camera;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(ParticleEngine.class)
abstract class ParticleEngineMixin {
   // Forge added this method, so its name is never obfuscated
   @WrapMethod(
      method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource$BufferSource;Lnet/minecraft/client/renderer/LightTexture;Lnet/minecraft/client/Camera;FLnet/minecraft/client/renderer/culling/Frustum;)V",
      remap = false
   )
   private void uranium$shareLight(
      PoseStack pose, MultiBufferSource.BufferSource buffers, LightTexture light, Camera camera, float partialTick, Frustum frustum, Operation<Void> original
   ) {
      ParticleLight.begin();

      try {
         original.call(pose, buffers, light, camera, partialTick, frustum);
      } finally {
         ParticleLight.end();
      }
   }
}
