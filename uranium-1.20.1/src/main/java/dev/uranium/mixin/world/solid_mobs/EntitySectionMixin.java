package dev.uranium.mixin.world.solid_mobs;

import dev.uranium.world.SolidMobs;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.entity.EntityAccess;
import net.minecraft.world.level.entity.EntitySection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntitySection.class)
abstract class EntitySectionMixin<T extends EntityAccess> implements SolidMobs.Holder {
   @Unique
   private List<Entity> uranium$solid;

   @Override
   public List<Entity> uranium$solid() {
      return this.uranium$solid;
   }

   @Inject(method = "add", at = @At("RETURN"))
   private void uranium$noteSolid(T entity, CallbackInfo ci) {
      if (SolidMobs.isSolid(entity)) {
         if (this.uranium$solid == null) {
            this.uranium$solid = new ArrayList<>();
         }

         this.uranium$solid.add((Entity)entity);
      }
   }

   @Inject(method = "remove", at = @At("RETURN"))
   private void uranium$dropSolid(T entity, CallbackInfoReturnable<Boolean> cir) {
      if (this.uranium$solid != null) {
         this.uranium$solid.remove(entity);
      }
   }
}
