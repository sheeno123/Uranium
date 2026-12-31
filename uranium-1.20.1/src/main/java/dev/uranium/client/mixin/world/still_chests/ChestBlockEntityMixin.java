package dev.uranium.client.mixin.world.still_chests;

import dev.uranium.client.entity.StillLid;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.ChestLidController;
import net.minecraft.world.level.block.entity.TrappedChestBlockEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(ChestBlockEntity.class)
abstract class ChestBlockEntityMixin implements StillLid {
   @Shadow
   @Final
   private ChestLidController chestLidController;

   /** Chests of other mods may do more in their ticks than move the lid. */
   @Override
   public boolean uranium$isStill() {
      Class<?> kind = this.getClass();
      return (kind == (Class<?>)ChestBlockEntity.class || kind == (Class<?>)TrappedChestBlockEntity.class) && ((StillLid)this.chestLidController).uranium$isStill();
   }
}
