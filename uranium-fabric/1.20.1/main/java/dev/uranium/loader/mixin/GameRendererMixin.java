package dev.uranium.loader.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.uranium.client.UraniumClient;
import dev.uranium.loader.RenderLevelStageEvent;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(GameRenderer.class)
abstract class GameRendererMixin {
   @WrapOperation(
      method = "renderLevel",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/renderer/LevelRenderer;renderLevel(Lcom/mojang/blaze3d/vertex/PoseStack;FJZLnet/minecraft/client/Camera;Lnet/minecraft/client/renderer/GameRenderer;Lnet/minecraft/client/renderer/LightTexture;Lorg/joml/Matrix4f;)V"
      )
   )
   private void uranium$afterLevel(
      LevelRenderer renderer, PoseStack pose, float partialTick, long limit, boolean outline, Camera camera, GameRenderer game, LightTexture light, Matrix4f projection, Operation<Void> original
   ) {
      original.call(renderer, pose, partialTick, limit, outline, camera, game, light, projection);
      UraniumClient.draw(new RenderLevelStageEvent(RenderLevelStageEvent.Stage.AFTER_LEVEL, pose, projection, partialTick, camera));
   }
}
