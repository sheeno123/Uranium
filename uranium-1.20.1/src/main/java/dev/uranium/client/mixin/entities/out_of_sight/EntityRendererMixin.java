package dev.uranium.client.mixin.entities.out_of_sight;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.uranium.client.entity.OutOfSight;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.Display.TextDisplay;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EntityRenderer.class)
abstract class EntityRendererMixin<T extends Entity> {
   @Shadow
   protected abstract boolean shouldShowName(T entity);

   @WrapOperation(
      method = "shouldRender",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/culling/Frustum;isVisible(Lnet/minecraft/world/phys/AABB;)Z")
   )
   private boolean uranium$canBeSeen(
      Frustum frustum,
      AABB box,
      Operation<Boolean> original,
      @Local(argsOnly = true) Entity entity,
      @Local(argsOnly = true, ordinal = 0) double cameraX,
      @Local(argsOnly = true, ordinal = 1) double cameraY,
      @Local(argsOnly = true, ordinal = 2) double cameraZ
   ) {
      return original.call(frustum, box) && (!OutOfSight.isHidden(box, cameraX, cameraY, cameraZ) || this.uranium$showsThroughWalls((T)entity));
   }

   @Unique
   private boolean uranium$showsThroughWalls(T entity) {
      return entity instanceof Player
         || entity instanceof TextDisplay
         || Minecraft.getInstance().shouldEntityAppearGlowing(entity)
         || this.shouldShowName(entity);
   }
}
