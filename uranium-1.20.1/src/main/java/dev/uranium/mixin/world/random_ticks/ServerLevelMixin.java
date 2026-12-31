package dev.uranium.mixin.world.random_ticks;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import dev.uranium.world.GrowingSections;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ServerLevel.class)
abstract class ServerLevelMixin {
   @Unique
   private static final int URANIUM$SECOND_LOOK = 64;

   @ModifyExpressionValue(
      method = "tickChunk",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/chunk/LevelChunk;getSections()[Lnet/minecraft/world/level/chunk/LevelChunkSection;")
   )
   private LevelChunkSection[] uranium$takeList(
      LevelChunkSection[] sections, @Local(argsOnly = true) LevelChunk chunk, @Share("growing") LocalRef<GrowingSections> growing
   ) {
      GrowingSections list = ((GrowingSections.Chunk)chunk).uranium$growingSections();
      if ((((ServerLevel)(Object)this).getGameTime() + chunk.getPos().x + chunk.getPos().z * 8L & 63L) == 0L) {
         list.lookAgain();
      }

      growing.set(list);
      return sections;
   }

   @WrapOperation(method = "tickChunk", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/chunk/LevelChunkSection;isRandomlyTicking()Z"))
   private boolean uranium$askTheList(
      LevelChunkSection section, Operation<Boolean> original, @Local(ordinal = 3) int index, @Share("growing") LocalRef<GrowingSections> growing
   ) {
      return ((GrowingSections)growing.get()).isGrowing(index);
   }
}
