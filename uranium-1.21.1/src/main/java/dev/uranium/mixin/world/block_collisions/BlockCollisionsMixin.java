package dev.uranium.mixin.world.block_collisions;

import com.google.common.collect.AbstractIterator;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.uranium.world.BlockSearch;
import java.util.function.BiFunction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.world.level.BlockCollisions;
import net.minecraft.world.level.CollisionGetter;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockCollisions.class)
abstract class BlockCollisionsMixin<T> extends AbstractIterator<T> {
   @Shadow
   @Final
   private AABB box;
   @Shadow
   @Final
   private CollisionContext context;
   @Shadow
   @Final
   private MutableBlockPos pos;
   @Shadow
   @Final
   private CollisionGetter collisionGetter;
   @Shadow
   @Final
   private boolean onlySuffocatingBlocks;
   @Shadow
   @Final
   private BiFunction<MutableBlockPos, VoxelShape, T> resultProvider;
   @Unique
   private BlockSearch<T> uranium$search;

   @WrapOperation(
      method = "<init>(Lnet/minecraft/world/level/CollisionGetter;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;ZLjava/util/function/BiFunction;)V",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/phys/shapes/Shapes;create(Lnet/minecraft/world/phys/AABB;)Lnet/minecraft/world/phys/shapes/VoxelShape;"
      )
   )
   private VoxelShape uranium$notNeeded(AABB box, Operation<VoxelShape> original) {
      return null;
   }

   @Inject(method = "computeNext", at = @At("HEAD"), cancellable = true)
   private void uranium$searchFaster(CallbackInfoReturnable<T> cir) {
      if (this.uranium$search == null) {
         this.uranium$search = new BlockSearch<>(this.collisionGetter, this.context, this.box, this.onlySuffocatingBlocks, this.pos, this.resultProvider);
      }

      T found = this.uranium$search.next();
      cir.setReturnValue(found != null ? found : this.endOfData());
   }
}
