package dev.uranium.world;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import net.minecraft.core.SectionPos;
import net.minecraft.util.AbortableIterationConsumer;
import net.minecraft.world.level.entity.EntityAccess;
import net.minecraft.world.level.entity.EntitySection;
import net.minecraft.world.phys.AABB;

public final class SectionLookup {
   private static final int MOST = 64;
   private static final int XZ_LIMIT = 2097152;
   private static final int Y_LIMIT = 524288;

   private SectionLookup() {
   }

   public static <T extends EntityAccess> boolean visit(
      Long2ObjectMap<EntitySection<T>> sections, AABB box, AbortableIterationConsumer<EntitySection<T>> output
   ) {
      int x0 = SectionPos.posToSectionCoord(box.minX - 2.0);
      int y0 = SectionPos.posToSectionCoord(box.minY - 4.0);
      int z0 = SectionPos.posToSectionCoord(box.minZ - 2.0);
      int x1 = SectionPos.posToSectionCoord(box.maxX + 2.0);
      int y1 = SectionPos.posToSectionCoord(box.maxY + 0.0);
      int z1 = SectionPos.posToSectionCoord(box.maxZ + 2.0);
      if (x0 >= -2097152
         && x1 < 2097152
         && z0 >= -2097152
         && z1 < 2097152
         && y0 >= -524288
         && y1 < 524288
         && (long)(x1 - x0 + 1) * (y1 - y0 + 1) * (z1 - z0 + 1) <= 64L) {
         for (int x = x0; x <= x1; x++) {
            if (visitZ(sections, x, y0, y1, Math.max(z0, 0), z1, output) || visitZ(sections, x, y0, y1, z0, Math.min(z1, -1), output)) {
               return true;
            }
         }

         return true;
      } else {
         return false;
      }
   }

   private static <T extends EntityAccess> boolean visitZ(
      Long2ObjectMap<EntitySection<T>> sections, int x, int y0, int y1, int from, int to, AbortableIterationConsumer<EntitySection<T>> output
   ) {
      for (int z = from; z <= to; z++) {
         if (visitY(sections, x, Math.max(y0, 0), y1, z, output) || visitY(sections, x, y0, Math.min(y1, -1), z, output)) {
            return true;
         }
      }

      return false;
   }

   private static <T extends EntityAccess> boolean visitY(
      Long2ObjectMap<EntitySection<T>> sections, int x, int from, int to, int z, AbortableIterationConsumer<EntitySection<T>> output
   ) {
      for (int y = from; y <= to; y++) {
         EntitySection<T> section = (EntitySection<T>)sections.get(SectionPos.asLong(x, y, z));
         if (section != null && !section.isEmpty() && section.getStatus().isAccessible() && output.accept(section).shouldAbort()) {
            return true;
         }
      }

      return false;
   }
}
