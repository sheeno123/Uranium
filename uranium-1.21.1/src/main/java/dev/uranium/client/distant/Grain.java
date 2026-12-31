package dev.uranium.client.distant;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.TextureUtil;
import java.util.Random;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

/** So that land in one color looks like it is made of blocks. The graphics card evens it out further away, which costs next to nothing. */
final class Grain {
   /** Blocks until it repeats. */
   static final int BLOCKS = 32;
   private static final int SIZE = BLOCKS * 16;
   /** How bright it is on average, so that land can make up for it. */
   static final float BRIGHT = 0.681F;
   private static final int LEVELS = 9;
   private static int id;

   private Grain() {
   }

   static int texture() {
      if (id == 0) {
         id = TextureUtil.generateTextureId();
         TextureUtil.prepareImage(id, LEVELS, SIZE, SIZE);
         NativeImage picture = new NativeImage(SIZE, SIZE, false);
         Random random = new Random(42L);
         float[] blocks = random(random, BLOCKS * BLOCKS, 0.8F);
         float[] quarters = random(random, BLOCKS * BLOCKS * 16, 0.72F);
         float[] points = random(random, SIZE * SIZE, 0.76F);

         for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
               int bright = Math.round(255.0F * blocks[y / 16 * BLOCKS + x / 16] * quarters[y / 4 * BLOCKS * 4 + x / 4] * points[y * SIZE + x]);
               picture.setPixelRGBA(x, y, 0xFF000000 | bright * 0x010101);
            }
         }

         picture.upload(0, 0, 0, 0, 0, SIZE, SIZE, false, false, true, true);
         GL30.glGenerateMipmap(GL11.GL_TEXTURE_2D);
         GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR_MIPMAP_LINEAR);
      }

      return id;
   }

   private static float[] random(Random random, int count, float least) {
      float[] values = new float[count];

      for (int i = 0; i < count; i++) {
         values[i] = least + (1.0F - least) * random.nextFloat();
      }

      return values;
   }
}