package dev.uranium.mixin.world.planned_ticks;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.function.LongPredicate;
import net.minecraft.world.ticks.LevelTicks;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LevelTicks.class)
abstract class LevelTicksMixin {
   @Shadow
   @Final
   private LongPredicate tickCheck;

   @ModifyExpressionValue(
      method = "sortContainersToTick",
      at = @At(value = "INVOKE", target = "Lit/unimi/dsi/fastutil/longs/Long2LongMap$Entry;getLongValue()J")
   )
   private long uranium$skipChunksThatMayNotRun(long nextTick, @Local(argsOnly = true) long currentTick, @Local(ordinal = 1) long chunk) {
      return nextTick <= currentTick && !this.tickCheck.test(chunk) ? Long.MAX_VALUE : nextTick;
   }
}
