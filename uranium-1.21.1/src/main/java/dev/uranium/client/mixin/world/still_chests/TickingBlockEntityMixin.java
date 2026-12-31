package dev.uranium.client.mixin.world.still_chests;

import dev.uranium.client.entity.StillLid;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.world.level.chunk.LevelChunk$BoundTickingBlockEntity")
abstract class TickingBlockEntityMixin {
   @Shadow
   @Final
   private BlockEntity blockEntity;

   @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
   private void uranium$leaveStillLids(CallbackInfo ci) {
      if (this.blockEntity instanceof StillLid lid && lid.uranium$isStill() && this.blockEntity.getLevel() != null && this.blockEntity.getLevel().isClientSide()) {
         ci.cancel();
      }
   }
}
