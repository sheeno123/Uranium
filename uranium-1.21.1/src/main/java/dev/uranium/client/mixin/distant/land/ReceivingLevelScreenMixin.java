package dev.uranium.client.mixin.distant.land;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.uranium.Uranium;
import dev.uranium.client.distant.DistantLand;
import net.minecraft.Util;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Nobody should have to watch the land appear. */
@Mixin(ReceivingLevelScreen.class)
abstract class ReceivingLevelScreenMixin {
   @Unique
   private static final long URANIUM$LONGEST = 60_000L;
   @Unique
   private long uranium$since;

   @WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/ReceivingLevelScreen;onClose()V"))
   private void uranium$waitForLand(ReceivingLevelScreen screen, Operation<Void> close) {
      long now = Util.getMillis();
      if (this.uranium$since == 0L) {
         this.uranium$since = now;
      }

      if (!DistantLand.isComing() || now - this.uranium$since > URANIUM$LONGEST) {
         Uranium.LOGGER.info("Distant land: {} still missing after {} ms", DistantLand.missing(), now - this.uranium$since);
         close.call(screen);
      }
   }

   /** Only once everything else is ready, so that monsters have to wait too. */
   @Inject(method = "isPauseScreen", at = @At("HEAD"), cancellable = true)
   private void uranium$pause(CallbackInfoReturnable<Boolean> pauses) {
      if (this.uranium$since != 0L) {
         pauses.setReturnValue(true);
      }
   }
}