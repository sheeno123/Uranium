package dev.uranium.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.uranium.Uranium;
import dev.uranium.client.distant.DistantLand;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import javax.annotation.Nullable;

/** VulkanMod translates these too, as long as every uniform, in and out has a line of its own. */
public final class Shaders {
   private static final Map<String, ShaderInstance> LOADED = new HashMap<>();

   private Shaders() {
   }

   public static void register(RegisterShadersEvent event) {
      LOADED.clear();
      DistantLand.stop();
      add(event, "menu", DefaultVertexFormat.POSITION_TEX_COLOR);
      add(event, "copy", DefaultVertexFormat.POSITION);
      add(event, "shrink", DefaultVertexFormat.POSITION);
      add(event, "pause_wave", DefaultVertexFormat.POSITION);
      add(event, "look_shadow", DefaultVertexFormat.POSITION);
      add(event, "look_light", DefaultVertexFormat.POSITION);
      add(event, "no_depth", DefaultVertexFormat.POSITION);
      add(event, "distant_land", DefaultVertexFormat.POSITION_COLOR_LIGHTMAP);
      add(event, "distant_land_whole", DefaultVertexFormat.POSITION_COLOR_LIGHTMAP);
      add(event, "distant_land_far", DefaultVertexFormat.POSITION_COLOR_LIGHTMAP);
   }

   private static void add(RegisterShadersEvent event, String name, VertexFormat format) {
      try {
         event.registerShader(new ShaderInstance(event.getResourceProvider(), ResourceLocation.fromNamespaceAndPath("uranium", name), format), shader -> LOADED.put(name, shader));
      } catch (IOException | RuntimeException e) {
         Uranium.LOGGER.error("The shader {} does not work here", name, e);
      }
   }

   public static @Nullable ShaderInstance get(String name) {
      return LOADED.get(name);
   }
}
