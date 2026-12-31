package dev.uranium.mixin.world.brains;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.behavior.BehaviorControl;
import net.minecraft.world.entity.ai.behavior.GateBehavior;
import net.minecraft.world.entity.ai.behavior.ShufflingList;
import net.minecraft.world.entity.ai.behavior.Behavior.Status;
import net.minecraft.world.entity.ai.behavior.GateBehavior.RunningPolicy;
import net.minecraft.world.entity.ai.behavior.ShufflingList.WeightedEntry;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GateBehavior.class)
abstract class GateBehaviorMixin<E extends LivingEntity> {
   @Shadow
   @Final
   private ShufflingList<BehaviorControl<? super E>> behaviors;

   @Shadow
   public abstract void doStop(ServerLevel var1, E var2, long var3);

   @Inject(method = "tickOrStop", at = @At("HEAD"), cancellable = true)
   private void uranium$tickInLoop(ServerLevel level, E body, long timestamp, CallbackInfo ci) {
      List<WeightedEntry<BehaviorControl<? super E>>> entries = this.behaviors.entries;

      for (int i = 0; i < entries.size(); i++) {
         BehaviorControl<? super E> behavior = entries.get(i).getData();
         if (behavior.getStatus() == Status.RUNNING) {
            behavior.tickOrStop(level, body, timestamp);
         }
      }

      boolean done = true;

      for (int i = 0; i < entries.size() && done; i++) {
         done = entries.get(i).getData().getStatus() != Status.RUNNING;
      }

      if (done) {
         this.doStop(level, body, timestamp);
      }

      ci.cancel();
   }

   @WrapOperation(
      method = "tryStart",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/ai/behavior/ShufflingList;stream()Ljava/util/stream/Stream;")
   )
   private Stream<BehaviorControl<? super E>> uranium$streamOnlyIfNeeded(
      ShufflingList<BehaviorControl<? super E>> list, Operation<Stream<BehaviorControl<? super E>>> original
   ) {
      return null;
   }

   @WrapOperation(
      method = "tryStart",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/entity/ai/behavior/GateBehavior$RunningPolicy;apply(Ljava/util/stream/Stream;Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/LivingEntity;J)V"
      )
   )
   private void uranium$startInLoop(
      RunningPolicy policy, Stream<BehaviorControl<? super E>> none, ServerLevel level, LivingEntity body, long timestamp, Operation<Void> original
   ) {
      if (policy != RunningPolicy.RUN_ONE && policy != RunningPolicy.TRY_ALL) {
         original.call(new Object[]{policy, this.behaviors.stream(), level, body, timestamp});
      } else {
         E self = (E)body;
         List<WeightedEntry<BehaviorControl<? super E>>> entries = this.behaviors.entries;

         for (int i = 0; i < entries.size(); i++) {
            BehaviorControl<? super E> behavior = entries.get(i).getData();
            if (behavior.getStatus() == Status.STOPPED && behavior.tryStart(level, self, timestamp) && policy == RunningPolicy.RUN_ONE) {
               return;
            }
         }
      }
   }
}
