package dev.uranium.world;

import java.util.List;
import net.minecraft.util.AbortableIterationConsumer.Continuation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.entity.EntitySection;
import net.minecraft.world.level.entity.EntitySectionStorage;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.scores.Team;
import net.minecraft.world.scores.Team.CollisionRule;

public final class Pushing {
   private Pushing() {
   }

   public static void find(EntitySectionStorage<Entity> sections, Entity pusher, AABB box, List<Entity> output) {
      Team ownTeam = pusher.getTeam();
      CollisionRule ownRule = ownTeam == null ? CollisionRule.ALWAYS : ownTeam.getCollisionRule();
      if (ownRule != CollisionRule.NEVER) {
         sections.forEachAccessibleNonEmptySection(box, section -> {
            find(section, pusher, box, ownTeam, ownRule, output);
            return Continuation.CONTINUE;
         });
      }
   }

   private static void find(EntitySection<Entity> section, Entity pusher, AABB box, Team ownTeam, CollisionRule ownRule, List<Entity> output) {
      List<Entity> all = section.storage.allInstances;

      for (int i = 0; i < all.size(); i++) {
         Entity entity = all.get(i);
         if (entity.getBoundingBox().intersects(box)
            && entity != pusher
            && !entity.isSpectator()
            && entity.isPushable()
            && allow(ownTeam, ownRule, entity.getTeam())) {
            output.add(entity);
         }
      }
   }

   private static boolean allow(Team ownTeam, CollisionRule ownRule, Team theirTeam) {
      CollisionRule theirRule = theirTeam == null ? CollisionRule.ALWAYS : theirTeam.getCollisionRule();
      if (theirRule == CollisionRule.NEVER) {
         return false;
      }

      boolean sameTeam = ownTeam != null && ownTeam.isAlliedTo(theirTeam);
      return !sameTeam || ownRule != CollisionRule.PUSH_OWN_TEAM && theirRule != CollisionRule.PUSH_OWN_TEAM
         ? sameTeam || ownRule != CollisionRule.PUSH_OTHER_TEAMS && theirRule != CollisionRule.PUSH_OTHER_TEAMS
         : false;
   }
}
