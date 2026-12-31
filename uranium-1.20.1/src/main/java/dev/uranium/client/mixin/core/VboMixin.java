package dev.uranium.client.mixin.core;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** VulkanMod describes every draw for a log of its developers, slowly, and then only looks whether that log is on. */
@Pseudo
@Mixin(targets = "net.vulkanmod.render.VBO", remap = false)
abstract class VboMixin {
   @Inject(method = "recordRoute", at = @At("HEAD"), cancellable = true, require = 0)
   private void uranium$onlyForDevelopers(CallbackInfo info) {
      if (!Boolean.getBoolean("vulkanmod.devMode")) {
         info.cancel();
      }
   }
}