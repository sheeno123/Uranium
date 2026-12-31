package dev.uranium.client.menu.paint;

import dev.uranium.client.menu.glow.Glow;
import dev.uranium.client.menu.glow.GlowStore;
import dev.uranium.client.menu.text.Shape;
import dev.uranium.client.menu.text.TextWidth;
import dev.uranium.client.menu.widget.Picture;
import org.jetbrains.annotations.Nullable;

public abstract class Canvas {
   private static final double INVISIBLE = 0.004;
   private final GlowStore glows;
   private final TextWidth font;

   protected Canvas(GlowStore glows, TextWidth font) {
      this.glows = glows;
      this.font = font;
   }

   public final TextWidth font() {
      return this.font;
   }

   public abstract void fill(int var1, int var2, int var3, int var4, int var5, double var6);

   public abstract void text(String var1, int var2, int var3, int var4, double var5);

   public abstract void letter(Shape var1, int var2, int var3, int var4, int var5, double var6);

   public abstract void largeText(String var1, int var2, int var3, int var4, double var5);

   public abstract void picture(Picture var1, int var2, int var3, int var4, int var5, int var6, double var7);

   protected abstract void add(Glow var1, int var2, int var3, double var4);

   public abstract void clip(int var1, int var2);

   public abstract void unclip();

   public static int round(double value) {
      return (int)Math.floor(value + 0.5);
   }

   public final void fill(int x, int y, int width, int height, int rgb) {
      this.fill(x, y, width, height, rgb, 1.0);
   }

   public final void square(double x, double y, int size, int rgb, double alpha) {
      this.fill(round(x), round(y), size, size, rgb, alpha);
   }

   public final void frame(int x, int y, int width, int height, int rgb, double alpha) {
      this.fill(x, y, width, 1, rgb, alpha);
      this.fill(x, y + height - 1, width, 1, rgb, alpha);
      this.fill(x, y + 1, 1, height - 2, rgb, alpha);
      this.fill(x + width - 1, y + 1, 1, height - 2, rgb, alpha);
   }

   public final void centredText(String text, int centreX, int y, int rgb, double alpha) {
      this.text(text, centreX - (this.font.of(text) >> 1), y, rgb, alpha);
   }

   public final void textGlow(String text, int x, int y, double strength) {
      if (strength > 0.004) {
         this.glow(this.glows.text(text), x, y, strength);
      }
   }

   public final void letterGlow(Shape letter, int x, int y, double strength) {
      if (strength > 0.004) {
         this.glow(this.glows.letter(letter), x, y, strength);
      }
   }

   public final void boxGlow(int x, int y, int width, int height, double strength) {
      if (strength > 0.004 && width > 0 && height > 0) {
         this.glow(this.glows.box(width, height), x, y, strength);
      }
   }

   public final void dotGlow(double x, double y, double strength) {
      this.glow(this.glows.dot(), round(x), round(y), strength);
   }

   public final void aura(double x, double y, double strength) {
      this.glow(this.glows.aura(), round(x), round(y), strength);
   }

   private void glow(@Nullable Glow glow, int x, int y, double strength) {
      if (glow != null && !(strength <= 0.004)) {
         for (double rest = strength; rest > 0.0; rest--) {
            this.add(glow, x - glow.pad(), y - glow.pad(), Math.min(1.0, rest));
         }
      }
   }
}
