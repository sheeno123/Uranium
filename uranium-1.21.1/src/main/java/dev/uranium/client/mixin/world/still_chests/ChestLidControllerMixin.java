package dev.uranium.client.mixin.world.still_chests;

import dev.uranium.client.entity.StillLid;
import net.minecraft.world.level.block.entity.ChestLidController;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(ChestLidController.class)
abstract class ChestLidControllerMixin implements StillLid {
   @Shadow
   private boolean shouldBeOpen;
   @Shadow
   private float openness;
   @Shadow
   private float oOpenness;

   @Override
   public boolean uranium$isStill() {
      return !this.shouldBeOpen && this.openness == 0.0F && this.oOpenness == 0.0F;
   }
}
