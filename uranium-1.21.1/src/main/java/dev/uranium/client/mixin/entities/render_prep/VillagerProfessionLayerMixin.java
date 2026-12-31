package dev.uranium.client.mixin.entities.render_prep;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.renderer.entity.layers.VillagerProfessionLayer;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(VillagerProfessionLayer.class)
abstract class VillagerProfessionLayerMixin {
   @Unique
   private final Map<String, Map<ResourceLocation, ResourceLocation>> uranium$textures = new HashMap<>();

   @WrapMethod(method = "getResourceLocation(Ljava/lang/String;Lnet/minecraft/resources/ResourceLocation;)Lnet/minecraft/resources/ResourceLocation;")
   private ResourceLocation uranium$rememberTexture(String type, ResourceLocation key, Operation<ResourceLocation> original) {
      return this.uranium$textures.computeIfAbsent(type, name -> new HashMap<>()).computeIfAbsent(key, name -> original.call(type, name));
   }
}
