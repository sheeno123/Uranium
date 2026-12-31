package dev.uranium.client.mixin.view.zoom;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.uranium.client.view.Zoom;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(MouseHandler.class)
abstract class MouseHandlerMixin {
   @WrapMethod(method = "onScroll")
   private void uranium$zoomWithWheel(long window, double x, double y, Operation<Void> original) {
      if (!Zoom.scroll(y)) {
         original.call(window, x, y);
      }
   }

   @WrapOperation(method = "turnPlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"))
   private void uranium$turnSlower(LocalPlayer player, double x, double y, Operation<Void> original) {
      original.call(player, x / Zoom.times(), y / Zoom.times());
   }
}
