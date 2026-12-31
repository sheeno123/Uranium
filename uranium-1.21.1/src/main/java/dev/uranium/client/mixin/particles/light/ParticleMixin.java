package dev.uranium.client.mixin.particles.light;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.uranium.client.particle.ParticleLight;
import net.minecraft.client.particle.Particle;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(Particle.class)
abstract class ParticleMixin {
   @Shadow
   protected double x;
   @Shadow
   protected double y;
   @Shadow
   protected double z;

   @WrapMethod(method = "getLightColor")
   private int uranium$lookUpEachBlockOnce(float partialTick, Operation<Integer> original) {
      if (!ParticleLight.isActive()) {
         return original.call(partialTick);
      }

      long block = BlockPos.asLong(Mth.floor(this.x), Mth.floor(this.y), Mth.floor(this.z));
      int light = ParticleLight.get(block);
      if (light == ParticleLight.UNKNOWN) {
         light = original.call(partialTick);
         ParticleLight.put(block, light);
      }

      return light;
   }
}
