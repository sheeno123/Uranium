package dev.uranium.client.menu.draw;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.uranium.client.ScreenPass;
import dev.uranium.client.Shaders;
import dev.uranium.client.menu.motion.PauseWave;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class WavePainter implements AutoCloseable {
   private static final int CELL = 4;
   private @Nullable TextureTarget scene;
   private @Nullable TextureTarget picture;
   private final Vector3f right = new Vector3f();
   private final Vector3f up = new Vector3f();
   private final Vector3f forward = new Vector3f();
   private final Matrix4f projection = new Matrix4f();
   private boolean hasDepth;
   private float maxDistance;

   public static boolean works() {
      return Shaders.get("pause_wave") != null;
   }

   public boolean fits(int width, int height) {
      return this.picture != null && this.picture.width == width && this.picture.height == height;
   }

   public void resize(int width, int height) {
      this.forgetScene();
      if (this.picture != null) {
         this.picture.destroyBuffers();
      }

      this.picture = new TextureTarget(width, height, false, Minecraft.ON_OSX);
   }

   public boolean hasScene() {
      return this.scene != null;
   }

   public void forgetScene() {
      if (this.scene != null) {
         this.scene.destroyBuffers();
         this.scene = null;
      }
   }

   public void capture(RenderTarget world, Camera camera, Matrix4f projection, int distance) {
      if (this.scene == null || this.scene.width != world.width || this.scene.height != world.height) {
         this.forgetScene();
         this.scene = new TextureTarget(world.width, world.height, true, Minecraft.ON_OSX);
      }

      this.hasDepth = world.useDepth;
      if (world.isStencilEnabled() && !this.scene.isStencilEnabled()) {
         // other mods want one, and depth can only be copied between equal formats
         this.scene.enableStencil();
      }

      if (this.hasDepth) {
         this.scene.copyDepthFrom(world);
      }

      ScreenPass.copyColor(world, this.scene);
      this.projection.set(projection);
      this.right.set(camera.getLeftVector()).negate();
      this.up.set(camera.getUpVector());
      this.forward.set(camera.getLookVector());
      this.maxDistance = 17.92F * distance + 28.0F;
   }

   public void paintPicture(PauseWave wave, double guiScale) {
      this.paint(this.picture, wave, guiScale);
      Minecraft.getInstance().getMainRenderTarget().bindWrite(true);
   }

   public void paint(RenderTarget to, PauseWave wave, double guiScale) {
      ShaderInstance shader = Shaders.get("pause_wave");
      shader.safeGetUniform("CamRight").set(this.right.x, this.right.y, this.right.z);
      shader.safeGetUniform("MaxDist").set(this.maxDistance);
      shader.safeGetUniform("CamUp").set(this.up.x, this.up.y, this.up.z);
      shader.safeGetUniform("CellSize").set((float)(CELL * guiScale));
      shader.safeGetUniform("CamForward").set(this.forward.x, this.forward.y, this.forward.z);
      shader.safeGetUniform("WaveTime").set((float)wave.time());
      shader.safeGetUniform("TanHalfFov").set(1.0F / this.projection.m00(), 1.0F / this.projection.m11());
      shader.safeGetUniform("ScreenSize2").set((float)this.scene.width, (float)this.scene.height);
      shader.safeGetUniform("DepthRow").set(this.projection.m22(), this.projection.m32());
      shader.safeGetUniform("Pausing").set(wave.isDarkeningWave() ? 1.0F : 0.0F);
      shader.safeGetUniform("Sweeping").set(wave.isSweeping() ? 1.0F : 0.0F);
      shader.safeGetUniform("HasDepth").set(this.hasDepth ? 1.0F : 0.0F);
      shader.safeGetUniform("TopFirst").set(ScreenPass.VULKAN ? 1.0F : 0.0F);
      ScreenPass.draw(to, shader, this.scene.getColorTextureId(), this.scene.getDepthTextureId());
   }

   public void show(GuiGraphics graphics) {
      graphics.flush();
      float top = ScreenPass.VULKAN ? 0.0F : 1.0F;
      Matrix4f pose = graphics.pose().last().pose();
      RenderSystem.setShader(GameRenderer::getPositionTexShader);
      RenderSystem.setShaderTexture(0, this.picture.getColorTextureId());
      RenderSystem.disableDepthTest();
      RenderSystem.disableBlend();
      BufferBuilder corners = Tesselator.getInstance().getBuilder();
      corners.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
      corners.vertex(pose, 0.0F, graphics.guiHeight(), 0.0F).uv(0.0F, 1.0F - top).endVertex();
      corners.vertex(pose, graphics.guiWidth(), graphics.guiHeight(), 0.0F).uv(1.0F, 1.0F - top).endVertex();
      corners.vertex(pose, graphics.guiWidth(), 0.0F, 0.0F).uv(1.0F, top).endVertex();
      corners.vertex(pose, 0.0F, 0.0F, 0.0F).uv(0.0F, top).endVertex();
      BufferUploader.drawWithShader(corners.end());
      RenderSystem.enableBlend();
      RenderSystem.enableDepthTest();
   }

   @Override
   public void close() {
      this.forgetScene();
      if (this.picture != null) {
         this.picture.destroyBuffers();
         this.picture = null;
      }
   }
}
