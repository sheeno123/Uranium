package dev.uranium.client.mixin.menus.replace_vanilla_screens;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.uranium.client.menu.page.Page;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardHandler.class)
abstract class KeyboardHandlerMixin {
   @Inject(method = "keyPress", at = @At("HEAD"))
   private void uranium$isHeldDown(long window, int key, int scancode, int action, int modifiers, CallbackInfo info) {
      Page.repeating = action == GLFW.GLFW_REPEAT;
   }

   @WrapOperation(method = "keyPress", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/KeyMapping;matches(II)Z"))
   private boolean uranium$chooseThisKeyInstead(KeyMapping mapping, int key, int scancode, Operation<Boolean> original) {
      return original.call(mapping, key, scancode) && !(Minecraft.getInstance().screen instanceof Page page && page.menu().listening() != null);
   }
}