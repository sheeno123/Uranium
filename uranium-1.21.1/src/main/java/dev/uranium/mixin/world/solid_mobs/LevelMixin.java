package dev.uranium.mixin.world.solid_mobs;

import dev.uranium.world.SolidMobs;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;

/** Overrides the default method of EntityGetter, because this version of Mixin cannot inject into interfaces. */
@Mixin(Level.class)
abstract class LevelMixin implements LevelAccessor {
   @Override
   public List<VoxelShape> getEntityCollisions(Entity source, AABB box) {
      if (box.getSize() < 1.0E-7) {
         return List.of();
      }

      Predicate<Entity> inTheWay = source == null ? EntitySelector.CAN_BE_COLLIDED_WITH : EntitySelector.NO_SPECTATORS.and(source::canCollideWith);
      AABB reach = box.inflate(1.0E-7);
      List<Entity> found = SolidMobs.find(this, source, reach, inTheWay);
      if (found == null) {
         found = this.getEntities(source, reach, inTheWay);
      }

      if (found.isEmpty()) {
         return List.of();
      }

      List<VoxelShape> shapes = new ArrayList<>(found.size());

      for (Entity entity : found) {
         shapes.add(Shapes.create(entity.getBoundingBox()));
      }

      return shapes;
   }
}
