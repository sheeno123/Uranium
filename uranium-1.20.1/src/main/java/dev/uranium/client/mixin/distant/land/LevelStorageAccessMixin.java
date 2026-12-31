package dev.uranium.client.mixin.distant.land;

import dev.uranium.client.distant.DistantLand;
import net.minecraft.world.level.storage.LevelStorageSource.LevelDirectory;
import net.minecraft.world.level.storage.LevelStorageSource.LevelStorageAccess;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelStorageAccess.class)
abstract class LevelStorageAccessMixin {
   @Shadow
   @Final
   LevelDirectory levelDirectory;

   @Inject(method = "deleteLevel", at = @At("RETURN"))
   private void uranium$deleteStoredDistantLand(CallbackInfo ci) {
      DistantLand.deleteWorld(this.levelDirectory.path());
   }
}