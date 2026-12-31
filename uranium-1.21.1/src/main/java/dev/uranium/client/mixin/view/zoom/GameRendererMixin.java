package dev.uranium.client.mixin.view.zoom;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.uranium.client.view.Zoom;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(GameRenderer.class)
abstract class GameRendererMixin {
   @WrapOperation(
      method = "renderLevel",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GameRenderer;getFov(Lnet/minecraft/client/Camera;FZ)D")
   )
   private double uranium$lookCloser(GameRenderer renderer, Camera camera, float partialTick, boolean usesSetting, Operation<Double> original) {
      return Zoom.angle(original.call(renderer, camera, partialTick, usesSetting));
   }

   @WrapOperation(
      method = "renderItemInHand",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GameRenderer;getFov(Lnet/minecraft/client/Camera;FZ)D")
   )
   private double uranium$zoomHand(GameRenderer renderer, Camera camera, float partialTick, boolean usesSetting, Operation<Double> original) {
      return Zoom.handAngle(original.call(renderer, camera, partialTick, usesSetting));
   }

   @WrapOperation(
      method = "renderLevel",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GameRenderer;bobView(Lcom/mojang/blaze3d/vertex/PoseStack;F)V")
   )
   private void uranium$shakeLess(GameRenderer renderer, PoseStack pose, float partialTick, Operation<Void> original) {
      if (Zoom.times() > 1.0 && Minecraft.getInstance().getCameraEntity() instanceof Player player) {
         float bob = player.bob;
         float before = player.oBob;
         player.bob = (float)(bob / Zoom.times());
         player.oBob = (float)(before / Zoom.times());
         original.call(renderer, pose, partialTick);
         player.bob = bob;
         player.oBob = before;
      } else {
         original.call(renderer, pose, partialTick);
      }
   }
}
