package dev.uranium.mixin.threads.startup;

import dev.uranium.thread.Startup;
import net.minecraft.CrashReport;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CrashReport.class)
abstract class CrashReportMixin {
   @Inject(method = "preload", at = @At("HEAD"), cancellable = true)
   private static void uranium$preloadInBackground(CallbackInfo info) {
      Startup.preloadCrashReport();
      info.cancel();
   }
}
