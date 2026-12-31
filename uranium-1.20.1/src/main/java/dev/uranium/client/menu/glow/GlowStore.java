package dev.uranium.client.menu.glow;

import dev.uranium.client.menu.text.MenuFont;
import dev.uranium.client.menu.text.Shape;
import it.unimi.dsi.fastutil.ints.Int2ObjectLinkedOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectLinkedOpenHashMap;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.Executor;
import org.jetbrains.annotations.Nullable;

public final class GlowStore {
   private static final int MOST_TEXTS = 200;
   private static final int MOST_BOXES = 100;
   private static final int MOST_LETTERS = 64;
   private static final int TITLE_CELL = 2;
   private static final Glow NOT_YET = new Glow(0, 0, 0, new int[0]);
   private final MenuFont font;
   private final Executor baker;
   private final GlowStore.Ready ready;
   private final Object2ObjectLinkedOpenHashMap<String, Glow> texts = new Object2ObjectLinkedOpenHashMap();
   private final Object2ObjectLinkedOpenHashMap<Shape, Glow> letters = new Object2ObjectLinkedOpenHashMap();
   private final Int2ObjectLinkedOpenHashMap<Glow> boxes = new Int2ObjectLinkedOpenHashMap();
   private final Queue<Runnable> finished = new ConcurrentLinkedQueue<>();
   private int baking;

   public GlowStore(MenuFont font, GlowStore.Ready ready, Executor baker) {
      this.font = font;
      this.ready = ready;
      this.baker = baker;
   }

   public Glow dot() {
      return this.ready.dot;
   }

   public Glow aura() {
      return this.ready.aura;
   }

   public @Nullable Glow text(String text) {
      Glow glow = (Glow)this.texts.getAndMoveToLast(text);
      if (glow == null) {
         makeRoom(this.texts, 200);
         this.texts.put(text, NOT_YET);
         this.bake(
            () -> this.font.canWrite(text) ? GlowBaker.bake(this.font.shape(text), 1, GlowBaker.TEXT) : NOT_YET, result -> this.texts.replace(text, result)
         );
         glow = (Glow)this.texts.get(text);
      }

      return glow == NOT_YET ? null : glow;
   }

   public @Nullable Glow letter(Shape letter) {
      Glow glow = this.ready.letters.get(letter);
      if (glow == null) {
         glow = (Glow)this.letters.getAndMoveToLast(letter);
      }

      if (glow == null) {
         makeRoom(this.letters, 64);
         this.letters.put(letter, NOT_YET);
         this.bake(() -> GlowBaker.bake(letter, 2, GlowBaker.TITLE), result -> this.letters.replace(letter, result));
         glow = (Glow)this.letters.get(letter);
      }

      return glow == NOT_YET ? null : glow;
   }

   public @Nullable Glow box(int width, int height) {
      int key = width << 16 | height;
      Glow glow = (Glow)this.boxes.getAndMoveToLast(key);
      if (glow == null) {
         while (this.boxes.size() >= 100) {
            this.boxes.removeFirst();
         }

         this.boxes.put(key, NOT_YET);
         this.bake(() -> GlowBaker.bake(Shape.box(width, height), 1, GlowBaker.BOX), result -> this.boxes.replace(key, result));
         glow = (Glow)this.boxes.get(key);
      }

      return glow == NOT_YET ? null : glow;
   }

   private static void makeRoom(Object2ObjectLinkedOpenHashMap<?, Glow> map, int most) {
      while (map.size() >= most) {
         map.removeFirst();
      }
   }

   private void bake(GlowStore.Recipe recipe, GlowStore.Shelf shelf) {
      this.baking++;
      this.baker.execute(() -> {
         Glow glow = NOT_YET;

         try {
            glow = recipe.bake();
         } finally {
            Glow result = glow;
            this.finished.add(() -> shelf.put(result));
         }
      });
      this.collect();
   }

   public void collect() {
      Runnable result;
      while ((result = this.finished.poll()) != null) {
         result.run();
         this.baking--;
      }
   }

   public boolean isBaking() {
      return this.baking > 0;
   }

   public record Ready(Glow dot, Glow aura, Map<Shape, Glow> letters) {
   }

   private interface Recipe {
      Glow bake();
   }

   private interface Shelf {
      void put(Glow var1);
   }
}
