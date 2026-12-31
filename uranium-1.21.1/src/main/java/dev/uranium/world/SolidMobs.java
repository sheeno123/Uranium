package dev.uranium.world;

import dev.uranium.compat.OwnVersion;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.util.AbortableIterationConsumer.Continuation;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.entity.PartEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.entity.LevelEntityGetterAdapter;
import net.minecraft.world.phys.AABB;

public final class SolidMobs {
   private static final OwnVersion SOLID = new OwnVersion(Entity.class, "canBeCollidedWith");
   private static final OwnVersion PICKY = new OwnVersion(Entity.class, "canCollideWith", Entity.class);
   private static final OwnVersion SEARCHES_ITSELF = new OwnVersion(Level.class, "getEntities", Entity.class, AABB.class, Predicate.class);

   private SolidMobs() {
   }

   public static boolean isSolid(Object entity) {
      return entity instanceof Entity && SOLID.get(entity.getClass());
   }

   public static List<Entity> find(Object world, Entity source, AABB box, Predicate<? super Entity> inTheWay) {
      if (world instanceof Level level
         && !SEARCHES_ITSELF.get(level.getClass())
         && (source == null || !PICKY.get(source.getClass()))
         && level.getEntities().getClass() == LevelEntityGetterAdapter.class) {
         List<Entity> found = new ArrayList<>();
         ((LevelEntityGetterAdapter)level.getEntities()).sectionStorage.forEachAccessibleNonEmptySection(box, section -> {
            List<Entity> solid = ((SolidMobs.Holder)section).uranium$solid();
            if (solid != null) {
               for (int i = 0; i < solid.size(); i++) {
                  Entity entity = solid.get(i);
                  if (entity.getBoundingBox().intersects(box) && entity != source && inTheWay.test(entity)) {
                     found.add(entity);
                  }
               }
            }

            return Continuation.CONTINUE;
         });

         for (PartEntity<?> part : level.getPartEntities()) {
            if (part != source && inTheWay.test(part) && box.intersects(part.getBoundingBox())) {
               found.add(part);
            }
         }

         return found;
      } else {
         return null;
      }
   }

   public interface Holder {
      List<Entity> uranium$solid();
   }
}
