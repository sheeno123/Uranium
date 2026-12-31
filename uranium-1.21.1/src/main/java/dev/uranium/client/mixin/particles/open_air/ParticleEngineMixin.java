package dev.uranium.client.mixin.particles.open_air;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.uranium.client.particle.OpenAir;
import net.minecraft.client.particle.ParticleEngine;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(ParticleEngine.class)
abstract class ParticleEngineMixin {
   @WrapMethod(method = "tick")
   private void uranium$forgetTheChunk(Operation<Void> original) {
      OpenAir.forget();

      try {
         original.call();
      } finally {
         OpenAir.forget();
      }
   }
}
