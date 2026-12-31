package dev.uranium.client.menu.draw;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.uranium.client.Shaders;
import java.util.Arrays;
import org.joml.Matrix4f;

final class QuadBatch {
   private static final int INTS = 7;
   private static final float TEXTURE = 4.8828125E-4F;
   private int[] quads = new int[3584];
   private int size;

   private static int pack(int x, int y) {
      return x & 65535 | y << 16;
   }

   void add(int left, int top, int right, int bottom, float u0, float v0, float u1, float v1, int color) {
      if (this.size == this.quads.length) {
         this.quads = Arrays.copyOf(this.quads, this.size * 2);
      }

      int[] quads = this.quads;
      int i = this.size;
      quads[i] = pack(left, top);
      quads[i + 1] = pack(right, bottom);
      quads[i + 2] = Float.floatToRawIntBits(u0 * 4.8828125E-4F);
      quads[i + 3] = Float.floatToRawIntBits(v0 * 4.8828125E-4F);
      quads[i + 4] = Float.floatToRawIntBits(u1 * 4.8828125E-4F);
      quads[i + 5] = Float.floatToRawIntBits(v1 * 4.8828125E-4F);
      quads[i + 6] = color;
      this.size = i + 7;
   }

   void clear() {
      this.size = 0;
   }

   boolean isEmpty() {
      return this.size == 0;
   }

   void draw(Matrix4f pose, int texture) {
      RenderSystem.setShader(() -> Shaders.get("menu"));
      RenderSystem.setShaderTexture(0, texture);
      RenderSystem.disableDepthTest();
      RenderSystem.enableBlend();
      BufferBuilder vertices = Tesselator.getInstance().getBuilder();
      vertices.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
      int[] quads = this.quads;

      for (int i = 0; i < this.size; i += 7) {
         float left = (short)quads[i];
         float top = quads[i] >> 16;
         float right = (short)quads[i + 1];
         float bottom = quads[i + 1] >> 16;
         float u0 = Float.intBitsToFloat(quads[i + 2]);
         float v0 = Float.intBitsToFloat(quads[i + 3]);
         float u1 = Float.intBitsToFloat(quads[i + 4]);
         float v1 = Float.intBitsToFloat(quads[i + 5]);
         int color = quads[i + 6];
         vertices.vertex(pose, left, top, 0.0F).uv(u0, v0).color(color).endVertex();
         vertices.vertex(pose, left, bottom, 0.0F).uv(u0, v1).color(color).endVertex();
         vertices.vertex(pose, right, bottom, 0.0F).uv(u1, v1).color(color).endVertex();
         vertices.vertex(pose, right, top, 0.0F).uv(u1, v0).color(color).endVertex();
      }

      BufferUploader.drawWithShader(vertices.end());
      RenderSystem.enableDepthTest();
      RenderSystem.defaultBlendFunc();
   }
}
