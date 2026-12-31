package dev.uranium.mixin.world.point_search;

import dev.uranium.world.PointSearch;
import dev.uranium.world.SectionColumns;
import java.util.function.Predicate;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiRecord;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.ai.village.poi.PoiManager.Occupancy;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PoiManager.class)
abstract class PoiManagerMixin {
   @Inject(method = "getInSquare", at = @At("HEAD"), cancellable = true)
   private void uranium$skipEmptySections(
      Predicate<Holder<PoiType>> type, BlockPos center, int radius, Occupancy occupancy, CallbackInfoReturnable<Stream<PoiRecord>> cir
   ) {
      cir.setReturnValue(StreamSupport.stream(new PointSearch((SectionColumns)this, type, center, radius, occupancy), false));
   }
}
