package dev.uranium.client.menu.draw;

import com.mojang.blaze3d.platform.NativeImage;
import dev.uranium.client.menu.glow.Glow;
import dev.uranium.client.menu.text.Shape;
import dev.uranium.client.menu.widget.Picture;
import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;
import java.util.function.IntUnaryOperator;
import net.minecraft.client.renderer.texture.DynamicTexture;
import org.jetbrains.annotations.Nullable;

final class Atlas implements AutoCloseable {
   static final int SIZE = 2048;
   private final DynamicTexture texture = new DynamicTexture(SIZE, SIZE, true);
   private final Shelves shelves = new Shelves(2048);
   private final Reference2ObjectOpenHashMap<Object, Atlas.Place> places = new Reference2ObjectOpenHashMap();
   private final Atlas.Place white;
   private boolean full;

   Atlas() {
      this.white = this.addWhite();
   }

   private Atlas.Place addWhite() {
      Atlas.Place place = new Atlas.Place(this.shelves.place(1, 1), 0);
      this.upload(place, 1, 1, i -> -1);
      return place;
   }

   int texture() {
      return this.texture.getId();
   }

   Atlas.Place white() {
      return this.white;
   }

   void startFrame() {
      if (this.full) {
         this.full = false;
         this.places.clear();
         this.shelves.clear();
         this.shelves.place(1, 1);
      }
   }

   private @Nullable Atlas.Place place(Object thing, int width, int height, int version) {
      int position = this.shelves.place(width, height);
      if (position == -1) {
         this.full = true;
         return null;
      } else {
         Atlas.Place place = new Atlas.Place(position, version);
         this.places.put(thing, place);
         return place;
      }
   }

   @Nullable Atlas.Place of(Shape shape) {
      Atlas.Place place = (Atlas.Place)this.places.get(shape);
      if (place == null && (place = this.place(shape, shape.width(), shape.height(), 0)) != null) {
         this.upload(place, shape.width(), shape.height(), i -> shape.lit()[i] ? -1 : 0);
      }

      return place;
   }

   @Nullable Atlas.Place of(Glow glow) {
      Atlas.Place place = (Atlas.Place)this.places.get(glow);
      if (place == null && (place = this.place(glow, glow.width(), glow.height(), 0)) != null) {
         this.upload(place, glow.width(), glow.height(), i -> glow.argb()[i] & 16777215);
      }

      return place;
   }

   @Nullable Atlas.Place of(Picture picture) {
      Atlas.Place place = (Atlas.Place)this.places.get(picture);
      if (place == null) {
         place = this.place(picture, picture.width(), picture.height(), picture.version() - 1);
      }

      if (place != null && place.version != picture.version()) {
         place.version = picture.version();
         this.upload(place, picture.width(), picture.height(), i -> premultiplied(picture.argb()[i]));
      }

      return place;
   }

   private static int premultiplied(int argb) {
      int alpha = argb >>> 24;
      if (alpha != 255 && alpha != 0) {
         int result = alpha << 24;

         for (int shift = 0; shift < 24; shift += 8) {
            result |= ((argb >> shift & 0xFF) * alpha + 127) / 255 << shift;
         }

         return result;
      } else {
         return alpha == 0 ? 0 : argb;
      }
   }

   private void upload(Atlas.Place place, int width, int height, IntUnaryOperator argb) {
      int left = Math.max(0, place.x - 1);
      int top = Math.max(0, place.y - 1);
      int right = Math.min(2048, place.x + width + 1);
      int bottom = Math.min(2048, place.y + height + 1);
      int columns = right - left;
      int rows = bottom - top;
      NativeImage pixels = this.texture.getPixels();

      for (int y = top; y < bottom; y++) {
         for (int x = left; x < right; x++) {
            int sx = x - place.x;
            int sy = y - place.y;
            int pixel = sx >= 0 && sx < width && sy >= 0 && sy < height ? argb.applyAsInt(sy * width + sx) : 0;
            pixels.setPixelRGBA(x, y, pixel & 0xFF00FF00 | pixel >> 16 & 0xFF | (pixel & 0xFF) << 16);
         }
      }

      this.texture.bind();
      pixels.upload(0, left, top, left, top, columns, rows, false, false);
   }

   @Override
   public void close() {
      this.texture.close();
   }

   static final class Place {
      final int x;
      final int y;
      private int version;

      private Place(int position, int version) {
         this.x = position & 65535;
         this.y = position >>> 16;
         this.version = version;
      }
   }
}
