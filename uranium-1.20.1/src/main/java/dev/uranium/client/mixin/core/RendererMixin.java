package dev.uranium.client.mixin.core;

import dev.uranium.client.view.GuiSize;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** VulkanMod makes everything it shows pictures with anew for another size of the GUI too, and the game ends when that happens often. */
@Pseudo
@Mixin(targets = "net.vulkanmod.vulkan.Renderer", remap = false)
abstract class RendererMixin {
   @Inject(method = "scheduleSwapChainUpdate", at = @At("HEAD"), cancellable = true, require = 0)
   private static void uranium$notForTheGui(CallbackInfo info) {
      if (GuiSize.isAllThatChanges) {
         info.cancel();
      }
   }
}