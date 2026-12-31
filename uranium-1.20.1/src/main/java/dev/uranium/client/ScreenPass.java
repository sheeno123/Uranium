package dev.uranium.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraftforge.fml.ModList;
import org.lwjgl.opengl.GL11;

/** One rectangle over a whole picture. */
public final class ScreenPass {
   /** Pictures start at the top in Vulkan and at the bottom in OpenGL. */
   public static final boolean VULKAN = ModList.get().isLoaded("vulkanmod");

   private ScreenPass() {
   }

   public static void copyColor(RenderTarget from, RenderTarget to) {
      ShaderInstance shader = Shaders.get("copy");
      from.bindRead();
      shader.safeGetUniform("Flip").set(VULKAN ? 1.0F : 0.0F);
      draw(to, shader, from.getColorTextureId());
      from.bindWrite(true);
   }

   /** The textures become Sampler0, Sampler1 and so on. The game takes them from its own list and not from the shader. */
   public static void draw(RenderTarget to, ShaderInstance shader, int... textures) {
      for (int i = 0; i < textures.length; i++) {
         RenderSystem.setShaderTexture(i, textures[i]);
      }

      to.bindWrite(true);
      RenderSystem.disableDepthTest();
      RenderSystem.depthMask(false);
      cover(shader);
      RenderSystem.depthMask(true);
      RenderSystem.enableDepthTest();
      RenderSystem.defaultBlendFunc();
   }

   /** VulkanMod ignores it when somebody clears the depth of the window in the middle of a frame. */
   public static void clearDepth() {
      if (!VULKAN) {
         RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
         return;
      }

      RenderSystem.colorMask(false, false, false, false);
      RenderSystem.enableDepthTest();
      RenderSystem.depthMask(true);
      RenderSystem.depthFunc(GL11.GL_ALWAYS);
      cover(Shaders.get("no_depth"));
      RenderSystem.depthFunc(GL11.GL_LEQUAL);
      RenderSystem.colorMask(true, true, true, true);
   }

   private static void cover(ShaderInstance shader) {
      RenderSystem.disableCull();
      RenderSystem.setShader(() -> shader);
      BufferBuilder corners = Tesselator.getInstance().getBuilder();
      corners.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
      corners.vertex(-1.0, -1.0, 0.0).endVertex();
      corners.vertex(1.0, -1.0, 0.0).endVertex();
      corners.vertex(1.0, 1.0, 0.0).endVertex();
      corners.vertex(-1.0, 1.0, 0.0).endVertex();
      BufferUploader.drawWithShader(corners.end());
      RenderSystem.enableCull();
   }
}
