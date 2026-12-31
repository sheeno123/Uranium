package dev.uranium.mixin.generation.biome_search;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.uranium.generation.biome.ClimateTree;
import java.util.List;
import net.minecraft.world.level.biome.Climate.DistanceMetric;
import net.minecraft.world.level.biome.Climate.ParameterList;
import net.minecraft.world.level.biome.Climate.RTree;
import net.minecraft.world.level.biome.Climate.TargetPoint;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ParameterList.class)
abstract class ParameterListMixin<T> {
   @Shadow
   @Final
   private RTree<T> index;
   @Unique
   private ClimateTree<T> uranium$tree;

   @Inject(method = "<init>(Ljava/util/List;)V", at = @At("TAIL"))
   private void uranium$makeTree(List<?> values, CallbackInfo ci) {
      this.uranium$tree = ClimateTree.of(this.index);
   }

   @WrapOperation(
      method = "findValueIndex(Lnet/minecraft/world/level/biome/Climate$TargetPoint;)Ljava/lang/Object;",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/biome/Climate$ParameterList;findValueIndex(Lnet/minecraft/world/level/biome/Climate$TargetPoint;Lnet/minecraft/world/level/biome/Climate$DistanceMetric;)Ljava/lang/Object;"
      )
   )
   private Object uranium$find(ParameterList<T> list, TargetPoint target, DistanceMetric<T> metric, Operation<Object> original) {
      ClimateTree<T> tree = this.uranium$tree;
      return tree != null && ClimateTree.canFind(target) ? tree.find(target) : original.call(new Object[]{list, target, metric});
   }
}
