package dev.uranium.mixin.world.planned_ticks;

import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerLevel.class)
abstract class ServerLevelMixin {
   @Shadow
   public abstract boolean shouldTickBlocksAt(long var1);

   @Inject(method = "isPositionTickingWithEntitiesLoaded", at = @At("HEAD"), cancellable = true)
   private void uranium$askForTheDistanceFirst(long chunk, CallbackInfoReturnable<Boolean> cir) {
      if (!this.shouldTickBlocksAt(chunk)) {
         cir.setReturnValue(false);
      }
   }
}
