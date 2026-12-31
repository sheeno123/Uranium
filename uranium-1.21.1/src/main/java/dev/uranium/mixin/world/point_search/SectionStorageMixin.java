package dev.uranium.mixin.world.point_search;

import com.llamalad7.mixinextras.sugar.Local;
import dev.uranium.world.SectionColumns;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.chunk.storage.SectionStorage;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SectionStorage.class)
abstract class SectionStorageMixin<R> implements SectionColumns {
   @Shadow
   @Final
   protected LevelHeightAccessor levelHeightAccessor;
   @Unique
   private final Long2ObjectOpenHashMap<Object[]> uranium$columns = new Long2ObjectOpenHashMap();

   @Shadow
   protected abstract Optional<R> getOrLoad(long var1);

   @Override
   public Object[] uranium$sectionsIn(int chunkX, int chunkZ) {
      long chunk = ChunkPos.asLong(chunkX, chunkZ);
      Object[] sections = (Object[])this.uranium$columns.get(chunk);
      if (sections == null) {
         List<R> found = new ArrayList<>();

         for (int y = this.levelHeightAccessor.getMinSection(); y < this.levelHeightAccessor.getMaxSection(); y++) {
            this.getOrLoad(SectionPos.asLong(chunkX, y, chunkZ)).ifPresent(found::add);
         }

         sections = found.toArray();
         this.uranium$columns.put(chunk, sections);
      }

      return sections;
   }

   @Inject(
      method = "getOrCreate",
      at = @At(value = "INVOKE", target = "Lit/unimi/dsi/fastutil/longs/Long2ObjectMap;put(JLjava/lang/Object;)Ljava/lang/Object;")
   )
   private void uranium$forgetChunkOf(long sectionPos, CallbackInfoReturnable<R> cir) {
      this.uranium$columns.remove(ChunkPos.asLong(SectionPos.x(sectionPos), SectionPos.z(sectionPos)));
   }

   @Inject(
      method = "readColumn(Lnet/minecraft/world/level/ChunkPos;Lnet/minecraft/resources/RegistryOps;Lnet/minecraft/nbt/CompoundTag;)V",
      at = @At("RETURN")
   )
   private void uranium$forgetChunk(CallbackInfo ci, @Local(argsOnly = true) ChunkPos pos) {
      this.uranium$columns.remove(pos.toLong());
   }
}
