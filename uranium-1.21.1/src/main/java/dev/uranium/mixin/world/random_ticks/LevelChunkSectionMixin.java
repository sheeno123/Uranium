package dev.uranium.mixin.world.random_ticks;

import dev.uranium.world.GrowingSections;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunkSection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LevelChunkSection.class)
abstract class LevelChunkSectionMixin implements GrowingSections.Section {
   @Unique
   private GrowingSections uranium$list;
   @Unique
   private boolean uranium$wasGrowing;

   @Shadow
   public abstract boolean isRandomlyTicking();

   @Override
   public void uranium$reportTo(GrowingSections list) {
      this.uranium$list = list;
      this.uranium$wasGrowing = this.isRandomlyTicking();
   }

   @Unique
   private void uranium$report() {
      if (this.uranium$list != null && this.isRandomlyTicking() != this.uranium$wasGrowing) {
         this.uranium$list.changed();
      }
   }

   @Inject(
      method = "setBlockState(IIILnet/minecraft/world/level/block/state/BlockState;Z)Lnet/minecraft/world/level/block/state/BlockState;",
      at = @At("RETURN")
   )
   private void uranium$afterChange(int x, int y, int z, BlockState state, boolean checkThreading, CallbackInfoReturnable<BlockState> cir) {
      this.uranium$report();
   }

   @Inject(method = "recalcBlockCounts", at = @At("RETURN"))
   private void uranium$afterCount(CallbackInfo ci) {
      this.uranium$report();
   }
}
