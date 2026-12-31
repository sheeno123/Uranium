package dev.uranium.client.mixin.core;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.platform.Window;
import dev.uranium.client.view.GuiSize;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The size of the GUI does not change how big the picture is, yet the game makes the pictures for its effects anew.
 * With VulkanMod that crashes, as the first one starts a frame, which makes them all anew itself and throws away those just being made.
 * Goes before VulkanMod, which has to find out in time that nothing has changed.
 */
@Mixin(value = Minecraft.class, priority = 900)
abstract class MinecraftMixin {
   @Shadow
   @Final
   private Window window;
   @Unique
   private int uranium$width;
   @Unique
   private int uranium$height;

   @Inject(method = "resizeDisplay", at = @At("HEAD"))
   private void uranium$compare(CallbackInfo info) {
      GuiSize.isAllThatChanges = this.window.getWidth() == this.uranium$width && this.window.getHeight() == this.uranium$height;
      this.uranium$width = this.window.getWidth();
      this.uranium$height = this.window.getHeight();
   }

   @WrapOperation(method = "resizeDisplay", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GameRenderer;resize(II)V"))
   private void uranium$onlyOtherSizes(GameRenderer renderer, int width, int height, Operation<Void> original) {
      if (!GuiSize.isAllThatChanges) {
         original.call(renderer, width, height);
      }
   }

   @Inject(method = "resizeDisplay", at = @At("RETURN"))
   private void uranium$done(CallbackInfo info) {
      GuiSize.isAllThatChanges = false;
   }
}