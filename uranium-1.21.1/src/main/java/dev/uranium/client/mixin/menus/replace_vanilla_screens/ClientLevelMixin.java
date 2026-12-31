package dev.uranium.client.mixin.menus.replace_vanilla_screens;

import dev.uranium.client.menu.data.LastFrame;
import dev.uranium.client.menu.page.MenuStyle;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientLevel.class)
abstract class ClientLevelMixin {
   @Inject(method = "disconnect", at = @At("HEAD"))
   private void uranium$leaveWorld(CallbackInfo info) {
      if (MenuStyle.isUranium()) {
         LastFrame.leaving();
      }
   }
}