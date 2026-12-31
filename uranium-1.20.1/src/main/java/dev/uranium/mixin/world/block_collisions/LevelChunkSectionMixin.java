package dev.uranium.mixin.world.block_collisions;

import dev.uranium.world.LargeShapes;
import java.lang.invoke.VarHandle;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.PalettedContainer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LevelChunkSection.class)
abstract class LevelChunkSectionMixin implements LargeShapes {
   @Unique
   private static final byte UNKNOWN = 0;
   @Unique
   private static final byte NO = 1;
   @Unique
   private static final byte MAYBE = 2;
   @Shadow
   @Final
   private PalettedContainer<BlockState> states;
   @Unique
   private byte uranium$reachesOut;

   @Override
   public boolean uranium$mayReachOut() {
      byte known = this.uranium$reachesOut;
      if (known != 0) {
         return known == 2;
      }

      if (!this.states.maybeHas(LargeShapes::reachesOut)) {
         this.uranium$reachesOut = 1;
         VarHandle.fullFence();
         if (!this.states.maybeHas(LargeShapes::reachesOut)) {
            return false;
         }
      }

      this.uranium$reachesOut = 2;
      return true;
   }

   @Inject(
      method = "setBlockState(IIILnet/minecraft/world/level/block/state/BlockState;Z)Lnet/minecraft/world/level/block/state/BlockState;",
      at = @At("RETURN")
   )
   private void uranium$noteBlock(int x, int y, int z, BlockState state, boolean checkThreading, CallbackInfoReturnable<BlockState> cir) {
      if (this.uranium$reachesOut != 2 && LargeShapes.reachesOut(state)) {
         this.uranium$reachesOut = 2;
      }
   }

   @Inject(method = {"recalcBlockCounts", "read"}, at = @At("RETURN"))
   private void uranium$forget(CallbackInfo ci) {
      this.uranium$reachesOut = 0;
   }
}
