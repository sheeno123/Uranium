package dev.uranium.client.menu.widget;

import dev.uranium.client.menu.text.Lines;
import dev.uranium.client.menu.text.TextWidth;

public final class LoadingView extends Widget {
   public static final int WIDTH = 160;
   private static final int WORLD_HEIGHT = 164;
   private static final int SERVER_HEIGHT = 96;
   private final LoadingView.Progress progress;
   private final boolean world;

   public LoadingView(LoadingView.Progress progress, boolean world) {
      super("loading", progress.name());
      this.progress = progress;
      this.world = world;
   }

   public LoadingView.Progress progress() {
      return this.progress;
   }

   public boolean isWorld() {
      return this.world;
   }

   @Override
   public int rowHeight() {
      return this.world ? 164 : 96;
   }

   @Override
   public boolean canFocus() {
      return false;
   }

   @Override
   protected String readValue() {
      return this.progress.status();
   }

   @Override
   protected void fit(TextWidth font) {
      this.setShown(Lines.clip(this.label(), this.width(), font), this.value(), font);
   }

   public interface Progress {
      String name();

      double fraction();

      String status();

      boolean isDone();
   }
}
