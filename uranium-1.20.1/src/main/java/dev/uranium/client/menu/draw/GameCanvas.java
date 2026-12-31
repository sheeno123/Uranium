package dev.uranium.client.menu.draw;

import dev.uranium.client.Shaders;
import dev.uranium.client.menu.glow.Glow;
import dev.uranium.client.menu.glow.GlowStore;
import dev.uranium.client.menu.paint.Canvas;
import dev.uranium.client.menu.text.MenuFont;
import dev.uranium.client.menu.text.Shape;
import dev.uranium.client.menu.widget.Picture;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.FastColor.ARGB32;
import org.jetbrains.annotations.Nullable;

public final class GameCanvas extends Canvas implements AutoCloseable {
   private static final int LETTER_GAP = 1;
   private final MenuFont letters;
   private final GameFont font;
   private final List<GameCanvas.GameText> texts = new ArrayList<>();
   private @Nullable Atlas atlas;
   private @Nullable QuadBatch batch;
   private int width;
   private int height;
   private int top;
   private int bottom;

   public GameCanvas(GlowStore glows, MenuFont letters, GameFont font) {
      super(glows, font);
      this.letters = letters;
      this.font = font;
   }

   public void warmUp(int width, int height) {
      if (Shaders.get("menu") != null) {
         if (this.atlas == null) {
            this.atlas = new Atlas();
         }

         if (this.batch == null || this.width != width || this.height != height) {
            this.width = width;
            this.height = height;
            this.batch = new QuadBatch();
         }
      }
   }

   public void start(int width, int height) {
      if (Shaders.get("menu") == null) {
         throw new IllegalStateException("The shader of the menus does not work here");
      }

      if (this.atlas == null) {
         this.atlas = new Atlas();
      }

      if (this.batch == null || this.width != width || this.height != height) {
         this.width = width;
         this.height = height;
         this.batch = new QuadBatch();
      }

      this.atlas.startFrame();
      this.batch.clear();
      this.texts.clear();
      this.unclip();
   }

   public void finish(GuiGraphics graphics) {
      if (!this.batch.isEmpty()) {
         graphics.flush();
         this.batch.draw(graphics.pose().last().pose(), this.atlas.texture());
      }

      for (int i = 0; i < this.texts.size(); i++) {
         GameCanvas.GameText text = this.texts.get(i);
         graphics.enableScissor(0, text.top, this.width, text.bottom);
         graphics.pose().pushPose();
         // above the items of the hotbar
         graphics.pose().translate(text.x, text.y, 400.0F);
         graphics.pose().scale(text.scale, text.scale, 1.0F);
         graphics.drawString(this.font.game(), this.font.line(text.text), 0, 0, text.color, false);
         graphics.pose().popPose();
         graphics.disableScissor();
      }
   }

   public boolean isOpen() {
      return this.atlas != null;
   }

   @Override
   public void close() {
      if (this.atlas != null) {
         this.atlas.close();
         this.atlas = null;
         this.batch = null;
      }
   }

   @Override
   public void clip(int top, int bottom) {
      this.top = Math.max(0, top);
      this.bottom = Math.min(this.height, bottom);
   }

   @Override
   public void unclip() {
      this.top = 0;
      this.bottom = this.height;
   }

   private static int color(int rgb, double alpha) {
      if (alpha <= 0.0) {
         return 0;
      }

      double a = Math.min(1.0, alpha);
      return ARGB32.color(round(255.0 * a), round((rgb >> 16 & 0xFF) * a), round((rgb >> 8 & 0xFF) * a), round((rgb & 0xFF) * a));
   }

   private void quad(@Nullable Atlas.Place place, float cell, int x, int y, int width, int height, int color) {
      int from = Math.max(y, this.top);
      int to = Math.min(y + height, this.bottom);
      if (place != null && from < to) {
         this.batch.add(x, from, x + width, to, place.x, place.y + (from - y) / cell, place.x + width / cell, place.y + (to - y) / cell, color);
      }
   }

   @Override
   public void fill(int x, int y, int width, int height, int rgb, double alpha) {
      int color = color(rgb, alpha);
      int from = Math.max(y, this.top);
      int to = Math.min(y + height, this.bottom);
      if (color != 0 && width > 0 && from < to) {
         Atlas.Place white = this.atlas.white();
         this.batch.add(x, from, x + width, to, white.x + 0.5F, white.y + 0.5F, white.x + 0.5F, white.y + 0.5F, color);
      }
   }

   @Override
   public void letter(Shape letter, int cell, int x, int y, int rgb, double alpha) {
      int color = color(rgb, alpha);
      if (color != 0) {
         this.quad(this.atlas.of(letter), cell, x, y, letter.width() * cell, letter.height() * cell, color);
      }
   }

   @Override
   public void text(String text, int x, int y, int rgb, double alpha) {
      int color = color(rgb, alpha);
      if (color != 0) {
         if (!this.letters.canWrite(text)) {
            this.write(text, x, y, rgb, alpha, 1);
         } else {
            int left = x;

            for (int i = 0; i < text.length(); i++) {
               char c = text.charAt(i);
               Shape letter = this.letters.letter(c);
               if (c != ' ') {
                  this.quad(this.atlas.of(letter), 1.0F, left, y, letter.width(), letter.height(), color);
               }

               left += letter.width() + 1;
            }
         }
      }
   }

   @Override
   public void largeText(String text, int centreX, int y, int rgb, double alpha) {
      if (alpha > 0.0) {
         this.write(text, centreX - this.font.of(text), y, rgb, alpha, 2);
      }
   }

   private void write(String text, int x, int y, int rgb, double alpha, int scale) {
      this.texts.add(new GameCanvas.GameText(text, x, y, round(255.0 * Math.min(1.0, alpha)) << 24 | rgb & 16777215, scale, this.top, this.bottom));
   }

   @Override
   public void picture(Picture picture, int cell, int x, int y, int width, int height, double alpha) {
      int color = color(16777215, alpha);
      if (color != 0) {
         this.quad(this.atlas.of(picture), cell, x, y, Math.min(width, picture.width() * cell), Math.min(height, picture.height() * cell), color);
      }
   }

   @Override
   protected void add(Glow glow, int x, int y, double strength) {
      this.quad(this.atlas.of(glow), 1.0F, x, y, glow.width(), glow.height(), color(16777215, strength));
   }

   private record GameText(String text, int x, int y, int color, int scale, int top, int bottom) {
   }
}
