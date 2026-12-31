package dev.uranium.mixin.world.entity_lookup;

import dev.uranium.world.SectionLookup;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import net.minecraft.util.AbortableIterationConsumer;
import net.minecraft.world.level.entity.EntityAccess;
import net.minecraft.world.level.entity.EntitySection;
import net.minecraft.world.level.entity.EntitySectionStorage;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntitySectionStorage.class)
abstract class EntitySectionStorageMixin<T extends EntityAccess> {
   @Shadow
   @Final
   private Long2ObjectMap<EntitySection<T>> sections;

   @Inject(method = "forEachAccessibleNonEmptySection", at = @At("HEAD"), cancellable = true)
   private void uranium$lookUpDirectly(AABB box, AbortableIterationConsumer<EntitySection<T>> output, CallbackInfo ci) {
      if (SectionLookup.visit(this.sections, box, output)) {
         ci.cancel();
      }
   }
}
