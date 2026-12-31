package dev.uranium.mixin.world.nearest_first;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.uranium.world.NearestFirst;
import java.util.Comparator;
import java.util.List;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.sensing.NearestItemSensor;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(NearestItemSensor.class)
abstract class NearestItemSensorMixin {
   @WrapOperation(
      method = "doTick(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/Mob;)V",
      at = @At(value = "INVOKE", target = "Ljava/util/List;sort(Ljava/util/Comparator;)V")
   )
   private void uranium$sort(List<ItemEntity> found, Comparator<ItemEntity> byDistance, Operation<Void> original, @Local(argsOnly = true) Mob body) {
      NearestFirst.sort(found, body);
   }
}
