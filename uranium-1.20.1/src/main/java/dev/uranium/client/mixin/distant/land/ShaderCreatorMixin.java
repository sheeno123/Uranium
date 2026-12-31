package dev.uranium.client.mixin.distant.land;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.uranium.client.distant.PackLand;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.client.renderer.ShaderInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.pipeline.programs.ShaderCreator", remap = false)
abstract class ShaderCreatorMixin {
   @ModifyExpressionValue(
      method = "create",
      at = @At(value = "INVOKE", target = "Lnet/irisshaders/iris/pipeline/transform/TransformPatcher;patchVanilla"),
      require = 0
   )
   private static Map<Object, String> uranium$leaveHole(Map<Object, String> sources, @Local(argsOnly = true, ordinal = 0) String name) {
      boolean water = name.startsWith("terrain_translucent");
      if (!water && !PackLand.isForLand(name)) {
         return sources;
      }

      // Oculus keeps the ones it has made
      Map<Object, String> changed = new HashMap<>(sources);
      PackLand.leaveHole(changed, water);
      return changed;
   }

   @Inject(method = "create", at = @At("RETURN"), require = 0)
   private static void uranium$makeWhole(
      @Coerce Object pipeline,
      String name,
      @Coerce Object source,
      @Coerce Object programId,
      @Coerce Object before,
      @Coerce Object after,
      @Coerce Object alpha,
      VertexFormat format,
      @Coerce Object inputs,
      @Coerce Object notifier,
      @Coerce Object parent,
      Supplier<?> flipped,
      @Coerce Object fog,
      boolean intensity,
      boolean bright,
      boolean shadow,
      boolean lines,
      @Coerce Object uniforms,
      CallbackInfoReturnable<ShaderInstance> made
   ) {
      // Emberlens rehearses first and makes nothing then
      if (PackLand.needsWhole(name) && made.getReturnValue() != null) {
         // the game keeps shaders by their name
         PackLand.makeWhole(made.getReturnValue(), pipeline, name + "_whole", source, programId, before, after, alpha, format, inputs, notifier, parent, flipped, fog, intensity, bright, shadow, lines, uniforms);
      }
   }
}