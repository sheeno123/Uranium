package dev.uranium.world;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.behavior.BehaviorControl;
import net.minecraft.world.entity.schedule.Activity;

public record BehaviorGroup<E extends LivingEntity>(Activity activity, List<BehaviorControl<? super E>> behaviors) {
   public static <E extends LivingEntity> List<BehaviorGroup<E>> list(Map<Integer, Map<Activity, Set<BehaviorControl<? super E>>>> byPriority) {
      List<BehaviorGroup<E>> groups = new ArrayList<>();

      for (Map<Activity, Set<BehaviorControl<? super E>>> byActivity : byPriority.values()) {
         for (Entry<Activity, Set<BehaviorControl<? super E>>> entry : byActivity.entrySet()) {
            List<BehaviorControl<? super E>> behaviors = new ArrayList<>(entry.getValue());
            groups.add(new BehaviorGroup<E>(entry.getKey(), behaviors));
         }
      }

      return groups;
   }
}
