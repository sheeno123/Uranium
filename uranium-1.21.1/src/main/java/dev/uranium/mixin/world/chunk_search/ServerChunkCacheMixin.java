package dev.uranium.mixin.world.chunk_search;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.uranium.world.RecentChunks;
import java.util.function.BooleanSupplier;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerChunkCache.class)
abstract class ServerChunkCacheMixin {
   @Unique
   private static final String URANIUM$GET_CHUNK = "getChunk(IILnet/minecraft/world/level/chunk/status/ChunkStatus;Z)Lnet/minecraft/world/level/chunk/ChunkAccess;";
   @Unique
   private static final String URANIUM$GET_CHUNK_NOW = "getChunkNow(II)Lnet/minecraft/world/level/chunk/LevelChunk;";
   @Unique
   private static final String URANIUM$STORE = "Lnet/minecraft/server/level/ServerChunkCache;storeInCache(JLnet/minecraft/world/level/chunk/ChunkAccess;Lnet/minecraft/world/level/chunk/status/ChunkStatus;)V";
   @Unique
   private final RecentChunks uranium$recent = new RecentChunks();

   @Shadow
   protected abstract void storeInCache(long var1, ChunkAccess var3, ChunkStatus var4);

   @Inject(
      method = "getChunk(IILnet/minecraft/world/level/chunk/status/ChunkStatus;Z)Lnet/minecraft/world/level/chunk/ChunkAccess;",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/server/level/ServerChunkCache;getChunkFutureMainThread(IILnet/minecraft/world/level/chunk/status/ChunkStatus;Z)Ljava/util/concurrent/CompletableFuture;"
      ),
      cancellable = true
   )
   private void uranium$find(int x, int z, ChunkStatus status, boolean load, CallbackInfoReturnable<ChunkAccess> cir) {
      if (status == ChunkStatus.FULL) {
         long pos = ChunkPos.asLong(x, z);
         ChunkAccess chunk = this.uranium$recent.find(pos, load);
         if (chunk != null) {
            this.storeInCache(pos, chunk, status);
            cir.setReturnValue(chunk);
         }
      }
   }

   @WrapOperation(
      method = "getChunk(IILnet/minecraft/world/level/chunk/status/ChunkStatus;Z)Lnet/minecraft/world/level/chunk/ChunkAccess;",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/server/level/ServerChunkCache;storeInCache(JLnet/minecraft/world/level/chunk/ChunkAccess;Lnet/minecraft/world/level/chunk/status/ChunkStatus;)V"
      )
   )
   private void uranium$remember(
      ServerChunkCache self, long pos, ChunkAccess chunk, ChunkStatus status, Operation<Void> original, @Local(argsOnly = true) boolean load
   ) {
      original.call(new Object[]{self, pos, chunk, status});
      if (chunk != null && status == ChunkStatus.FULL) {
         this.uranium$recent.remember(pos, chunk, load);
      }
   }

   @Inject(
      method = "getChunkNow(II)Lnet/minecraft/world/level/chunk/LevelChunk;",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerChunkCache;getVisibleChunkIfPresent(J)Lnet/minecraft/server/level/ChunkHolder;"),
      cancellable = true
   )
   private void uranium$findNow(int x, int z, CallbackInfoReturnable<LevelChunk> cir) {
      long pos = ChunkPos.asLong(x, z);
      if (this.uranium$recent.find(pos, false) instanceof LevelChunk chunk) {
         this.storeInCache(pos, chunk, ChunkStatus.FULL);
         cir.setReturnValue(chunk);
      }
   }

   @WrapOperation(
      method = "getChunkNow(II)Lnet/minecraft/world/level/chunk/LevelChunk;",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/server/level/ServerChunkCache;storeInCache(JLnet/minecraft/world/level/chunk/ChunkAccess;Lnet/minecraft/world/level/chunk/status/ChunkStatus;)V"
      )
   )
   private void uranium$rememberNow(ServerChunkCache self, long pos, ChunkAccess chunk, ChunkStatus status, Operation<Void> original) {
      original.call(new Object[]{self, pos, chunk, status});
      this.uranium$recent.remember(pos, chunk, false);
   }

   @Inject(method = "clearCache", at = @At("HEAD"))
   private void uranium$forget(CallbackInfo ci) {
      this.uranium$recent.forgetAll();
   }

   @Inject(
      method = "tick",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/server/level/DistanceManager;purgeStaleTickets()V",
         shift = Shift.AFTER
      )
   )
   private void uranium$forgetTickets(BooleanSupplier haveTime, boolean tickChunks, CallbackInfo ci) {
      this.uranium$recent.forgetAll();
   }
}
