package dev.uranium.client.entity;

import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.AABB;

public final class OutOfSight {
   private OutOfSight() {
   }

   public static boolean isHidden(AABB box, double cameraX, double cameraY, double cameraZ) {
      return Minecraft.getInstance().levelRenderer instanceof Search search && search.uranium$isHidden(box, cameraX, cameraY, cameraZ);
   }

   public interface Search {
      boolean uranium$isHidden(AABB box, double cameraX, double cameraY, double cameraZ);
   }
}
