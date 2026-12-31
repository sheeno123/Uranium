package dev.uranium.client.menu.widget;

import dev.uranium.client.menu.motion.Motion;
import java.util.Arrays;
import org.jetbrains.annotations.Nullable;

public final class WorldPicture extends Widget {
   public static final int WIDTH = 190;
   public static final int HEIGHT = 90;
   private @Nullable Picture source;
   private final @Nullable Picture[] steps = new Picture[11];
   private int madeForWidth;
   private int madeForHeight;

   public WorldPicture(String label) {
      super("world_picture", label);
   }

   public void show(@Nullable Picture source) {
      if (source != this.source) {
         this.source = source;
         Arrays.fill(this.steps, null);
      }
   }

   @Override
   public int rowHeight() {
      return 90;
   }

   @Override
   public boolean canFocus() {
      return false;
   }

   public int block(boolean motion) {
      return motion ? Motion.pictureBlock(this.sinceChange()) : 1;
   }

   public @Nullable Picture inBlocks(int block) {
      if (this.source == null) {
         return null;
      }

      if (this.madeForWidth != this.width() || this.madeForHeight != this.height()) {
         this.madeForWidth = this.width();
         this.madeForHeight = this.height();
         Arrays.fill(this.steps, null);
      }

      Picture picture = this.steps[block];
      if (picture == null) {
         this.steps[block] = picture = this.source.fillBlocks(this.width(), this.height(), block);
      }

      return picture;
   }
}
