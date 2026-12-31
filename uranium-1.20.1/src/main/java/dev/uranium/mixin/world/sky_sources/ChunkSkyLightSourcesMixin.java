package dev.uranium.mixin.world.sky_sources;

import dev.uranium.world.SkySources;
import net.minecraft.util.BitStorage;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.lighting.ChunkSkyLightSources;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChunkSkyLightSources.class)
abstract class ChunkSkyLightSourcesMixin {
   @Shadow
   @Final
   private int minY;
   @Shadow
   @Final
   private BitStorage heightmap;

   @Inject(method = "fillFrom", at = @At("HEAD"), cancellable = true)
   private void uranium$allColumnsAtOnce(ChunkAccess chunk, CallbackInfo ci) {
      if (SkySources.canFill(chunk.getSections())) {
         SkySources.fill(chunk.getSections(), chunk.getMinSection(), this.minY, this.heightmap);
         ci.cancel();
      }
   }
}
