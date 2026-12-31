package dev.uranium.client.mixin.world.still_chests;

import dev.uranium.client.entity.StillLid;
import net.minecraft.world.level.block.entity.ChestLidController;
import net.minecraft.world.level.block.entity.EnderChestBlockEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(EnderChestBlockEntity.class)
abstract class EnderChestBlockEntityMixin implements StillLid {
   @Shadow
   @Final
   private ChestLidController chestLidController;

   @Override
   public boolean uranium$isStill() {
      return (Class<?>)this.getClass() == EnderChestBlockEntity.class && ((StillLid)this.chestLidController).uranium$isStill();
   }
}
