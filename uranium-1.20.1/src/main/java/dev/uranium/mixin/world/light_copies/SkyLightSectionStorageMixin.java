package dev.uranium.mixin.world.light_copies;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.uranium.world.SharedLightMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.world.level.chunk.DataLayer;
import net.minecraft.world.level.lighting.SkyLightSectionStorage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(SkyLightSectionStorage.class)
abstract class SkyLightSectionStorageMixin {
   @ModifyExpressionValue(method = "<init>", at = @At(value = "NEW", target = "it/unimi/dsi/fastutil/longs/Long2ObjectOpenHashMap"))
   private static Long2ObjectOpenHashMap<DataLayer> uranium$shareWhatStays(Long2ObjectOpenHashMap<DataLayer> map) {
      return new SharedLightMap();
   }
}
