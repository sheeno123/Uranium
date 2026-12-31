package dev.uranium.client.mixin.distant.land;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.uranium.client.distant.DistantLand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** It hides finished chunks below and above the player. Distant land leaves a hole for every finished chunk, so there would be nothing at all. */
@Pseudo
@Mixin(targets = "com.betterfpsdist.event.ClientEventHandler", remap = false)
abstract class BetterFpsDistMixin {
   /** Only chunks are compared with this, mobs are not. */
   @WrapOperation(
      method = "onClientTick",
      at = @At(value = "FIELD", target = "Lcom/betterfpsdist/event/ClientEventHandler;maxSqDist:I", opcode = 179),
      require = 0
   )
   private static void uranium$hideNoChunks(int most, Operation<Void> original) {
      original.call(DistantLand.isOn() ? Integer.MAX_VALUE : most);
   }
}