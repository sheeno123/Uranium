package dev.uranium.loader.mixin;

import dev.uranium.client.UraniumClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
abstract class MinecraftMixin {
   @Unique
   private ClientLevel uranium$level;

   /** Every way into another world and out of all of them goes through here. */
   @Inject(method = "updateLevelInEngines", at = @At("HEAD"))
   private void uranium$leaveWorld(ClientLevel level, CallbackInfo info) {
      ClientLevel before = this.uranium$level;
      this.uranium$level = level;
      if (before != null && before != level) {
         UraniumClient.leaveWorld(before);
      }
   }
}
