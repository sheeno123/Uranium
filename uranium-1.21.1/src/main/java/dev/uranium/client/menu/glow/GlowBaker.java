package dev.uranium.client.menu.glow;

import dev.uranium.client.menu.motion.Motion;
import dev.uranium.client.menu.text.Shape;

public final class GlowBaker {
   public static final GlowBaker.Blur[] TEXT = new GlowBaker.Blur[]{new GlowBaker.Blur(2.0, 0.35), new GlowBaker.Blur(7.0, 0.55)};
   public static final GlowBaker.Blur[] TITLE = new GlowBaker.Blur[]{
      new GlowBaker.Blur(2.0, 0.4), new GlowBaker.Blur(7.0, 0.5), new GlowBaker.Blur(20.0, 0.45)
   };
   public static final GlowBaker.Blur[] LOGO = new GlowBaker.Blur[]{
      new GlowBaker.Blur(3.0, 0.45), new GlowBaker.Blur(11.0, 0.5), new GlowBaker.Blur(34.0, 0.5)
   };
   public static final GlowBaker.Blur[] BOX = new GlowBaker.Blur[]{new GlowBaker.Blur(2.0, 0.5), new GlowBaker.Blur(6.0, 0.5)};
   public static final GlowBaker.Blur[] DOT = new GlowBaker.Blur[]{new GlowBaker.Blur(2.0, 0.9), new GlowBaker.Blur(7.0, 1.6)};
   public static final GlowBaker.Blur[] AURA = new GlowBaker.Blur[]{new GlowBaker.Blur(24.0, 0.9)};
   private static final double REACH = 2.8;
   private static final int RED = 57;
   private static final int GREEN = 255;
   private static final int BLUE = 20;

   private GlowBaker() {
   }

   public static int pad(GlowBaker.Blur[] blurs) {
      return reach(blurs[blurs.length - 1]);
   }

   private static int reach(GlowBaker.Blur blur) {
      return (int)Math.ceil(blur.radius * 2.8);
   }

   public static Glow bake(Shape shape, int cell, GlowBaker.Blur[] blurs) {
      int pad = pad(blurs);
      int width = shape.width() * cell + pad * 2;
      int height = shape.height() * cell + pad * 2;
      float[] source = new float[width * height];

      for (int y = 0; y < shape.height() * cell; y++) {
         for (int x = 0; x < shape.width() * cell; x++) {
            if (shape.isLit(x / cell, y / cell)) {
               source[(pad + y) * width + pad + x] = 1.0F;
            }
         }
      }

      float[] sum = new float[width * height];

      for (GlowBaker.Blur blur : blurs) {
         add(blur, source, sum, width, height);
      }

      return new Glow(width, height, pad, colors(sum));
   }

   private static void add(GlowBaker.Blur blur, float[] source, float[] sum, int width, int height) {
      int reach = reach(blur);
      double[] weights = new double[2 * reach + 1];
      double total = 0.0;

      for (int i = -reach; i <= reach; i++) {
         total += weights[i + reach] = Math.exp(-(i * i) / (2.0 * blur.radius * blur.radius));
      }

      float[] sideways = new float[width * height];

      for (int y = 0; y < height; y++) {
         for (int x = 0; x < width; x++) {
            float value = source[y * width + x];
            if (value != 0.0F) {
               for (int i = Math.max(-reach, -x); i <= reach && x + i < width; i++) {
                  sideways[y * width + x + i] = (float)(sideways[y * width + x + i] + value * weights[i + reach] / total);
               }
            }
         }
      }

      for (int y = 0; y < height; y++) {
         for (int i = Math.max(-reach, -y); i <= reach && y + i < height; i++) {
            double weight = weights[i + reach];

            for (int x = 0; x < width; x++) {
               float value = sideways[y * width + x];
               if (value > 1.0E-4) {
                  sum[(y + i) * width + x] = (float)(sum[(y + i) * width + x] + value * weight / total * blur.amount);
               }
            }
         }
      }
   }

   private static int[] colors(float[] sum) {
      int[] argb = new int[sum.length];

      for (int i = 0; i < argb.length; i++) {
         double noise = sum[i] > 0.003 ? Motion.hash(i) - 0.5 : -1.0;
         argb[i] = 0xFF000000 | channel(sum[i] * 57.0F + noise) << 16 | channel(sum[i] * 255.0F + noise) << 8 | channel(sum[i] * 20.0F + noise);
      }

      return argb;
   }

   private static int channel(double value) {
      return (int)Math.max(0.0, Math.min(255.0, Math.rint(value)));
   }

   public record Blur(double radius, double amount) {
   }
}
