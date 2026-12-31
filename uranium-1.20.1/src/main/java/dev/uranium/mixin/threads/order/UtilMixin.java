package dev.uranium.mixin.threads.order;

import java.util.concurrent.ForkJoinPool.ForkJoinWorkerThreadFactory;
import java.util.concurrent.ForkJoinWorkerThread;
import java.util.concurrent.ThreadFactory;
import net.minecraft.Util;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(Util.class)
abstract class UtilMixin {
   @Unique
   private static final int uranium$BACKGROUND = 4;

   @ModifyArg(
      method = "makeExecutor",
      at = @At(
         value = "INVOKE",
         target = "Ljava/util/concurrent/ForkJoinPool;<init>(ILjava/util/concurrent/ForkJoinPool$ForkJoinWorkerThreadFactory;Ljava/lang/Thread$UncaughtExceptionHandler;Z)V",
         remap = false
      )
   )
   private static ForkJoinWorkerThreadFactory uranium$goAfterTheGame(ForkJoinWorkerThreadFactory factory) {
      return pool -> {
         ForkJoinWorkerThread thread = factory.newThread(pool);
         thread.setPriority(uranium$BACKGROUND);
         return thread;
      };
   }

   @ModifyArg(
      method = "makeIoExecutor",
      at = @At(
         value = "INVOKE",
         target = "Ljava/util/concurrent/Executors;newCachedThreadPool(Ljava/util/concurrent/ThreadFactory;)Ljava/util/concurrent/ExecutorService;",
         remap = false
      )
   )
   private static ThreadFactory uranium$goAfterTheGame(ThreadFactory factory) {
      return task -> {
         Thread thread = factory.newThread(task);
         thread.setPriority(uranium$BACKGROUND);
         return thread;
      };
   }
}
