package dev.uranium.mixin.world.pushing;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.uranium.world.Pushing;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.entity.LevelEntityGetterAdapter;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LivingEntity.class)
abstract class LivingEntityMixin {
   @WrapOperation(
      method = "pushEntities",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/Level;getEntities(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;)Ljava/util/List;"
      )
   )
   private List<Entity> uranium$search(Level level, Entity pusher, AABB box, Predicate<? super Entity> pushable, Operation<List<Entity>> original) {
      if (level instanceof ServerLevel && level.getPartEntities().isEmpty() && level.getEntities() instanceof LevelEntityGetterAdapter<Entity> getter) {
         List<Entity> found = new ArrayList<>();
         Pushing.find(getter.sectionStorage, pusher, box, found);
         return found;
      }

      return original.call(level, pusher, box, pushable);
   }
}
