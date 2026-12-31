package dev.uranium.client.mixin.particles.removal;

import com.google.common.collect.EvictingQueue;
import java.util.Collection;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.particles.ParticleGroup;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ParticleEngine.class)
abstract class ParticleEngineMixin {
   @Shadow
   private void tickParticle(Particle particle) {
   }

   @Shadow
   private void updateCount(ParticleGroup group, int change) {
   }

   @Inject(method = "tickParticleList", at = @At("HEAD"), cancellable = true)
   private void uranium$passThemOn(Collection<Particle> particles, CallbackInfo ci) {
      if (particles instanceof EvictingQueue<Particle> queue) {
         for (int left = queue.size(); left > 0; left--) {
            Particle particle = queue.poll();
            this.tickParticle(particle);
            if (particle.isAlive()) {
               queue.add(particle);
            } else {
               particle.getParticleGroup().ifPresent(group -> this.updateCount(group, -1));
            }
         }

         ci.cancel();
      }
   }
}
