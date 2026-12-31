package dev.uranium.mixin.world.entity_lookup;

import java.util.List;
import net.minecraft.util.AbortableIterationConsumer;
import net.minecraft.util.ClassInstanceMultiMap;
import net.minecraft.util.AbortableIterationConsumer.Continuation;
import net.minecraft.world.level.entity.EntityAccess;
import net.minecraft.world.level.entity.EntitySection;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntitySection.class)
abstract class EntitySectionMixin<T extends EntityAccess> {
   @Shadow
   @Final
   private ClassInstanceMultiMap<T> storage;

   @Inject(
      method = "getEntities(Lnet/minecraft/world/phys/AABB;Lnet/minecraft/util/AbortableIterationConsumer;)Lnet/minecraft/util/AbortableIterationConsumer$Continuation;",
      at = @At("HEAD"),
      cancellable = true
   )
   private void uranium$goThroughAll(AABB box, AbortableIterationConsumer<T> output, CallbackInfoReturnable<Continuation> cir) {
      List<T> all = this.storage.allInstances;

      for (int i = 0; i < all.size(); i++) {
         T entity = all.get(i);
         if (entity.getBoundingBox().intersects(box) && output.accept(entity).shouldAbort()) {
            cir.setReturnValue(Continuation.ABORT);
            return;
         }
      }

      cir.setReturnValue(Continuation.CONTINUE);
   }

   @Inject(
      method = "getEntities(Lnet/minecraft/world/level/entity/EntityTypeTest;Lnet/minecraft/world/phys/AABB;Lnet/minecraft/util/AbortableIterationConsumer;)Lnet/minecraft/util/AbortableIterationConsumer$Continuation;",
      at = @At("HEAD"),
      cancellable = true
   )
   private <U extends T> void uranium$goThroughKind(
      EntityTypeTest<T, U> kind, AABB box, AbortableIterationConsumer<? super U> output, CallbackInfoReturnable<Continuation> cir
   ) {
      List<T> found = this.uranium$list(kind.getBaseClass());

      for (int i = 0; i < found.size(); i++) {
         U entity = (U)kind.tryCast(found.get(i));
         if (entity != null && entity.getBoundingBox().intersects(box) && output.accept(entity).shouldAbort()) {
            cir.setReturnValue(Continuation.ABORT);
            return;
         }
      }

      cir.setReturnValue(Continuation.CONTINUE);
   }

   @Unique
   private List<T> uranium$list(Class<? extends T> kind) {
      List<T> found = this.storage.byClass.get(kind);
      if (found == null) {
         this.storage.find(kind);
         found = this.storage.byClass.get(kind);
      }

      return found;
   }
}
