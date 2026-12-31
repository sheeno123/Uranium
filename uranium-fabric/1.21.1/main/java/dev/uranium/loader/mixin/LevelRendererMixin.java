package dev.uranium.loader.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.uranium.client.UraniumClient;
import dev.uranium.loader.RenderLevelStageEvent;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LevelRenderer.class)
abstract class LevelRendererMixin {
   @WrapOperation(
      method = "renderLevel",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/renderer/LevelRenderer;renderSky(Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;FLnet/minecraft/client/Camera;ZLjava/lang/Runnable;)V"
      )
   )
   private void uranium$afterSky(
      LevelRenderer renderer, Matrix4f view, Matrix4f projection, float partialTick, Camera camera, boolean foggy, Runnable fog, Operation<Void> original,
      @Local(argsOnly = true) DeltaTracker time
   ) {
      original.call(renderer, view, projection, partialTick, camera, foggy, fog);
      UraniumClient.draw(new RenderLevelStageEvent(RenderLevelStageEvent.Stage.AFTER_SKY, view, projection, time, camera));
   }

   @WrapOperation(
      method = "renderLevel",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/renderer/LevelRenderer;renderSectionLayer(Lnet/minecraft/client/renderer/RenderType;DDDLorg/joml/Matrix4f;Lorg/joml/Matrix4f;)V"
      )
   )
   private void uranium$afterBlocks(
      LevelRenderer renderer, RenderType type, double x, double y, double z, Matrix4f view, Matrix4f projection, Operation<Void> original,
      @Local(argsOnly = true) DeltaTracker time, @Local(argsOnly = true) Camera camera
   ) {
      original.call(renderer, type, x, y, z, view, projection);
      if (type == RenderType.cutout()) {
         UraniumClient.draw(new RenderLevelStageEvent(RenderLevelStageEvent.Stage.AFTER_CUTOUT_BLOCKS, view, projection, time, camera));
      } else if (type == RenderType.translucent()) {
         UraniumClient.draw(new RenderLevelStageEvent(RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS, view, projection, time, camera));
      }
   }
}
