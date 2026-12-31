package dev.uranium.client.menu.page;

import dev.uranium.client.menu.draw.GameCanvas;
import dev.uranium.client.menu.draw.GameFont;
import dev.uranium.client.menu.glow.GlowStore;
import dev.uranium.client.menu.paint.Canvas;
import dev.uranium.client.menu.paint.PagePainter;
import dev.uranium.client.menu.state.Menu;
import dev.uranium.client.menu.state.Session;
import dev.uranium.client.menu.text.Lettering;
import java.util.function.Consumer;
import java.util.function.DoubleSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import org.jetbrains.annotations.Nullable;

public final class Menus {
   private static @Nullable Menus instance;
   private final Session session = new Session(new UiSounds(), MenuSettings::hasAnimation);
   private final GlowStore glows;
   private final GameFont font;
   private final GameCanvas canvas;
   private final PagePainter painter;
   private DoubleSupplier clock = new Menus.RealTime();

   private Menus() {
      Prepared prepared = Prepared.get();
      this.glows = prepared.glows();
      this.painter = prepared.painter();
      this.font = new GameFont(prepared.letters(), Minecraft.getInstance().font);
      this.canvas = new GameCanvas(this.glows, prepared.letters(), this.font);
   }

   public static Menus get() {
      if (instance == null) {
         instance = new Menus();
      }

      return instance;
   }

   public Session session() {
      return this.session;
   }

   public GlowStore glows() {
      return this.glows;
   }

   GameFont font() {
      return this.font;
   }

   public void setClock(DoubleSupplier clock) {
      this.clock = clock;
   }

   double step() {
      return this.clock.getAsDouble();
   }

   public static boolean areReady() {
      return instance != null;
   }

   int titleWidth(String title) {
      Lettering letters = Lettering.title(title, Prepared.get().letters());
      return letters == null ? 2 * this.font.of(title) : letters.width();
   }

   void warmUp(int width, int height) {
      this.canvas.warmUp(width, height);
   }

   void paint(GuiGraphics graphics, Menu menu, @Nullable String title) {
      this.glows.collect();
      this.canvas.start(menu.frame().width(), menu.frame().height());
      this.painter.paint(this.canvas, menu, title, true);
      this.canvas.finish(graphics);
   }

   public void draw(GuiGraphics graphics, Consumer<Canvas> painter) {
      this.canvas.start(graphics.guiWidth(), graphics.guiHeight());
      painter.accept(this.canvas);
      this.canvas.finish(graphics);
   }

   static void screenChanges() {
      if (instance != null && instance.canvas.isOpen()) {
         Minecraft minecraft = Minecraft.getInstance();
         minecraft.tell(() -> {
            if (Page.in(minecraft.screen) == null) {
               instance.canvas.close();
            }
         });
      }
   }

   private static final class RealTime implements DoubleSupplier {
      private long last = System.nanoTime();

      @Override
      public double getAsDouble() {
         long now = System.nanoTime();
         double seconds = Math.min(0.05, (now - this.last) / 1.0E9);
         this.last = now;
         return seconds;
      }
   }
}
