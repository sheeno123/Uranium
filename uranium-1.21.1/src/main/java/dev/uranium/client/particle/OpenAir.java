package dev.uranium.client.particle;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.uranium.world.LargeShapes;
import net.minecraft.util.Mth;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.CollisionGetter;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class OpenAir {
   private static final double EPSILON = 1.0E-7;
   private static final int MOST_BLOCKS = 64;
   private static final OpenAir MEMORY = new OpenAir();
   private CollisionGetter level;
   private int chunkX;
   private int chunkZ;
   private int minSectionY;
   private LevelChunkSection[] sections;

   private OpenAir() {
   }

   public static void forget() {
      MEMORY.level = null;
      MEMORY.sections = null;
   }

   public static boolean isAround(CollisionGetter level, AABB box, Vec3 movement) {
      return RenderSystem.isOnRenderThread() && MEMORY.check(level, box, movement);
   }

   private boolean check(CollisionGetter level, AABB box, Vec3 movement) {
      int x0 = Mth.floor(box.minX + Math.min(movement.x, 0.0) - 1.0E-7);
      int y0 = Mth.floor(box.minY + Math.min(movement.y, 0.0) - 1.0E-7);
      int z0 = Mth.floor(box.minZ + Math.min(movement.z, 0.0) - 1.0E-7);
      int x1 = Mth.floor(box.maxX + Math.max(movement.x, 0.0) + 1.0E-7);
      int y1 = Mth.floor(box.maxY + Math.max(movement.y, 0.0) + 1.0E-7);
      int z1 = Mth.floor(box.maxZ + Math.max(movement.z, 0.0) + 1.0E-7);
      if ((long)(x1 - x0 + 1) * (y1 - y0 + 1) * (z1 - z0 + 1) > 64L) {
         return false;
      }

      for (int chunkX = x0 - 1 >> 4; chunkX <= x1 + 1 >> 4; chunkX++) {
         for (int chunkZ = z0 - 1 >> 4; chunkZ <= z1 + 1 >> 4; chunkZ++) {
            LevelChunkSection[] sections = this.sectionsOf(level, chunkX, chunkZ);
            if (sections == null) {
               return false;
            }

            int last = Math.min(sections.length - 1, (y1 + 1 >> 4) - this.minSectionY);

            for (int i = Math.max(0, (y0 - 1 >> 4) - this.minSectionY); i <= last; i++) {
               LevelChunkSection section = sections[i];
               if (!section.hasOnlyAir()
                  && (LargeShapes.mayReachOut(section) || !isAir(section, chunkX << 4, i + this.minSectionY << 4, chunkZ << 4, x0, y0, z0, x1, y1, z1))) {
                  return false;
               }
            }
         }
      }

      return true;
   }

   private static boolean isAir(LevelChunkSection section, int sectionX, int sectionY, int sectionZ, int x0, int y0, int z0, int x1, int y1, int z1) {
      for (int y = Math.max(y0, sectionY); y <= Math.min(y1, sectionY + 15); y++) {
         for (int z = Math.max(z0, sectionZ); z <= Math.min(z1, sectionZ + 15); z++) {
            for (int x = Math.max(x0, sectionX); x <= Math.min(x1, sectionX + 15); x++) {
               if (!section.getBlockState(x & 15, y & 15, z & 15).isAir()) {
                  return false;
               }
            }
         }
      }

      return true;
   }

   private LevelChunkSection[] sectionsOf(CollisionGetter level, int chunkX, int chunkZ) {
      if (this.sections == null || this.level != level || this.chunkX != chunkX || this.chunkZ != chunkZ) {
         BlockGetter chunk = level.getChunkForCollisions(chunkX, chunkZ);
         boolean plain = chunk != null && (chunk.getClass() == LevelChunk.class || chunk.getClass() == ProtoChunk.class);
         this.sections = plain ? ((ChunkAccess)chunk).getSections() : null;
         this.minSectionY = plain ? ((ChunkAccess)chunk).getMinSection() : 0;
         this.level = level;
         this.chunkX = chunkX;
         this.chunkZ = chunkZ;
      }

      return this.sections;
   }
}

