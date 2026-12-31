package dev.uranium.client.distant;

import com.mojang.blaze3d.platform.NativeImage;
import dev.uranium.distant.LandColors;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.renderer.texture.DynamicTexture;
import org.jetbrains.annotations.Nullable;

/** Which textures land has. A color with {@link LandColors#PAINTED} is a number in here, so that the shader can look it up. */
final class LandPaints implements AutoCloseable {
   private static final int TEXELS = 6;
   private static final int ROW = 64;
   private static final int ROWS = 256;
   private static final int MOST = ROW * ROWS;
   private static final int LEAVES = 32768;
   private final Map<Paint, Integer> numbers = new ConcurrentHashMap<>();
   private final int[] all = new int[MOST * TEXELS];
   private final int[] looks = new int[MOST];
   private int count;
   private int uploaded;
   private final NativeImage picture = new NativeImage(ROW * TEXELS, ROWS, true);
   private final DynamicTexture texture = new DynamicTexture(this.picture);

   int number(@Nullable Layer base, @Nullable Layer over, boolean turns, boolean leaves, int tint, int average) {
      Paint paint = new Paint(base, over, turns, leaves, tint);
      Integer known = this.numbers.get(paint);
      return LandColors.PAINTED | (known != null ? known : this.add(paint, average));
   }

   // shortcut: after 16384 different ones, the rest looks like the first. The game with all its blocks and biomes needs a few hundred
   private synchronized int add(Paint paint, int average) {
      Integer known = this.numbers.get(paint);
      if (known != null || this.count == MOST) {
         return known != null ? known : 0;
      }

      int number = this.count++;
      this.looks[number] = average | (paint.leaves ? LEAVES : 0);
      int at = number * TEXELS;
      int flags = (paint.base == null ? 0 : paint.base.tinted ? 3 : 1) | (paint.over == null ? 0 : paint.over.tinted ? 12 : 4) | (paint.turns ? 16 : 0);
      this.all[at] = paint.tint >> 16 & 0xFF | paint.tint & 0xFF00 | (paint.tint & 0xFF) << 16 | flags << 24;
      this.put(at + 1, paint.base);
      this.put(at + 3, paint.over);
      this.all[at + 5] = (average >> 10) * 255 / 31 | (average >> 5 & 31) * 255 / 31 << 8 | (average & 31) * 255 / 31 << 16;
      this.numbers.put(paint, number);
      return number;
   }

   private void put(int at, @Nullable Layer layer) {
      if (layer != null) {
         this.all[at] = layer.x | layer.y << 16;
         this.all[at + 1] = layer.width | layer.height << 16;
      }
   }

   /** Biomes that go over into each other need many more. */
   boolean isRoomy() {
      return this.count < MOST / 4 * 3;
   }

   int average(int color) {
      return (color & LandColors.PAINTED) == 0 ? color & 32767 : this.looks[color & 32767] & 32767;
   }

   boolean isLeaves(int color) {
      return (color & LandColors.PAINTED) != 0 && (this.looks[color & 32767] & LEAVES) != 0;
   }

   /** Everything that is already on the graphics card has its number in here. */
   synchronized int texture() {
      if (this.uploaded != this.count) {
         for (int i = this.uploaded * TEXELS; i < this.count * TEXELS; i++) {
            this.picture.setPixelRGBA(i % (ROW * TEXELS), i / (ROW * TEXELS), this.all[i]);
         }

         this.uploaded = this.count;
         this.texture.upload();
      }

      return this.texture.getId();
   }

   @Override
   public void close() {
      this.texture.close();
   }

   /** In the texture of all blocks. */
   record Layer(int x, int y, int width, int height, boolean tinted) {
   }

   private record Paint(@Nullable Layer base, @Nullable Layer over, boolean turns, boolean leaves, int tint) {
   }
}