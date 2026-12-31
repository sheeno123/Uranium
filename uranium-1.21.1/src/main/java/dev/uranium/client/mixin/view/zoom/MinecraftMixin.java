package dev.uranium.client.mixin.view.zoom;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.uranium.client.view.Zoom;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Minecraft.class)
abstract class MinecraftMixin {
   // C is also the key that saves a creative hotbar
   @WrapOperation(
      method = "handleKeybinds",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/screens/inventory/CreativeModeInventoryScreen;handleHotbarLoadOrSave(Lnet/minecraft/client/Minecraft;IZZ)V"
      )
   )
   private void uranium$keepHotbar(Minecraft minecraft, int slot, boolean load, boolean save, Operation<Void> original) {
      if (Zoom.isHeldWith(load ? minecraft.options.keyLoadHotbarActivator : minecraft.options.keySaveHotbarActivator)) {
         minecraft.player.getInventory().selected = slot;
      } else {
         original.call(minecraft, slot, load, save);
      }
   }
}
