package dev.uranium.client.mixin.entities.out_of_sight;

import dev.uranium.client.entity.OutOfSight;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicReference;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.ViewArea;
import net.minecraft.client.renderer.chunk.ChunkRenderDispatcher.RenderChunk;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

@Mixin(LevelRenderer.class)
abstract class LevelRendererMixin implements OutOfSight.Search {
   @Unique
   private static final double uranium$MARGIN = 1.0;
   @Unique
   private final BlockPos.MutableBlockPos uranium$pos = new BlockPos.MutableBlockPos();
   @Shadow
   @Final
   private AtomicReference<LevelRenderer.RenderChunkStorage> renderChunkStorage;
   @Shadow
   private ViewArea viewArea;
   @Shadow
   private Future<?> lastFullRenderChunkUpdate;
   @Shadow
   private boolean needsFullRenderChunkUpdate;
   @Shadow
   private double prevCamX;
   @Shadow
   private double prevCamY;
   @Shadow
   private double prevCamZ;

   @Override
   public boolean uranium$isHidden(AABB box, double cameraX, double cameraY, double cameraZ) {
      LevelRenderer.RenderChunkStorage reached = this.renderChunkStorage.get();
      if (this.viewArea == null || reached == null || this.uranium$isBehind(cameraX, cameraY, cameraZ)) {
         return false;
      }

      int maxX = SectionPos.posToSectionCoord(box.maxX + uranium$MARGIN);
      int maxY = SectionPos.posToSectionCoord(box.maxY + uranium$MARGIN);
      int maxZ = SectionPos.posToSectionCoord(box.maxZ + uranium$MARGIN);

      for (int x = SectionPos.posToSectionCoord(box.minX - uranium$MARGIN); x <= maxX; x++) {
         for (int z = SectionPos.posToSectionCoord(box.minZ - uranium$MARGIN); z <= maxZ; z++) {
            for (int y = SectionPos.posToSectionCoord(box.minY - uranium$MARGIN); y <= maxY; y++) {
               this.uranium$pos.set(x << 4, y << 4, z << 4);
               RenderChunk section = this.viewArea.getRenderChunkAt(this.uranium$pos);
               // the area wraps around, so a place outside of it finds a section somewhere else
               if (section == null || !section.getOrigin().equals(this.uranium$pos) || reached.renderInfoMap.get(section) != null) {
                  return false;
               }
            }
         }
      }

      return reached == this.renderChunkStorage.get();
   }

   @Unique
   private boolean uranium$isBehind(double cameraX, double cameraY, double cameraZ) {
      return this.needsFullRenderChunkUpdate
         || this.lastFullRenderChunkUpdate == null
         || !this.lastFullRenderChunkUpdate.isDone()
         || Math.floor(cameraX / 8.0) != this.prevCamX
         || Math.floor(cameraY / 8.0) != this.prevCamY
         || Math.floor(cameraZ / 8.0) != this.prevCamZ;
   }
}
