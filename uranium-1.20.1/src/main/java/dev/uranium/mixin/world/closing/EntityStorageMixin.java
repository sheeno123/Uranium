package dev.uranium.mixin.world.closing;

import dev.uranium.thread.OneByOne;
import java.util.concurrent.Executor;
import net.minecraft.world.level.chunk.storage.EntityStorage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(EntityStorage.class)
abstract class EntityStorageMixin {
   /** Once the server has stopped, it runs everything at once instead of putting it into a list. */
   @ModifyArg(
      method = "<init>",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/util/thread/ProcessorMailbox;create(Ljava/util/concurrent/Executor;Ljava/lang/String;)Lnet/minecraft/util/thread/ProcessorMailbox;"),
      index = 0
   )
   private Executor uranium$oneByOne(Executor server) {
      return new OneByOne(server);
   }
}
