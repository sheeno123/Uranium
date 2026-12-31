package dev.uranium.mixin.world.brains;

import dev.uranium.world.BehaviorGroup;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.behavior.Behavior.Status;
import net.minecraft.world.entity.ai.behavior.BehaviorControl;
import net.minecraft.world.entity.schedule.Activity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Brain.class)
abstract class BrainMixin<E extends LivingEntity> {
   @Shadow
   @Final
   private Map<Integer, Map<Activity, Set<BehaviorControl<? super E>>>> availableBehaviorsByPriority;
   @Shadow
   @Final
   private Set<Activity> activeActivities;
   @Unique
   private List<BehaviorGroup<E>> uranium$groups;

   @Inject(method = {"addActivityAndRemoveMemoriesWhenStopped", "removeAllBehaviors"}, at = @At("RETURN"))
   private void uranium$forgetGroups(CallbackInfo ci) {
      this.uranium$groups = null;
   }

   @Unique
   private List<BehaviorGroup<E>> uranium$groups() {
      List<BehaviorGroup<E>> groups = this.uranium$groups;
      if (groups == null) {
         groups = BehaviorGroup.list(this.availableBehaviorsByPriority);
         this.uranium$groups = groups;
      }

      return groups;
   }

   @Inject(method = "startEachNonRunningBehavior", at = @At("HEAD"), cancellable = true)
   private void uranium$startFromList(ServerLevel level, E body, CallbackInfo ci) {
      long time = level.getGameTime();
      List<BehaviorGroup<E>> groups = this.uranium$groups();

      for (int i = 0; i < groups.size(); i++) {
         BehaviorGroup<E> group = groups.get(i);
         if (this.activeActivities.contains(group.activity())) {
            List<BehaviorControl<? super E>> behaviors = group.behaviors();

            for (int j = 0; j < behaviors.size(); j++) {
               BehaviorControl<? super E> behavior = behaviors.get(j);
               if (behavior.getStatus() == Status.STOPPED) {
                  behavior.tryStart(level, body, time);
               }
            }
         }
      }

      ci.cancel();
   }

   @Inject(method = "getRunningBehaviors", at = @At("HEAD"), cancellable = true)
   private void uranium$runningFromList(CallbackInfoReturnable<List<BehaviorControl<? super E>>> cir) {
      List<BehaviorControl<? super E>> running = new ObjectArrayList<>();
      List<BehaviorGroup<E>> groups = this.uranium$groups();

      for (int i = 0; i < groups.size(); i++) {
         List<BehaviorControl<? super E>> behaviors = groups.get(i).behaviors();

         for (int j = 0; j < behaviors.size(); j++) {
            BehaviorControl<? super E> behavior = behaviors.get(j);
            if (behavior.getStatus() == Status.RUNNING) {
               running.add(behavior);
            }
         }
      }

      cir.setReturnValue(running);
   }
}
