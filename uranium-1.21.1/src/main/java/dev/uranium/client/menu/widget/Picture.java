package dev.uranium.client.menu.widget;

public final class Picture {
   private final int width;
   private final int height;
   private final int[] argb;
   private int version;

   public Picture(int width, int height, int[] argb) {
      if (argb.length != width * height) {
         throw new IllegalArgumentException(argb.length + " pixels are not " + width + " x " + height);
      }

      this.width = width;
      this.height = height;
      this.argb = argb;
   }

   public int width() {
      return this.width;
   }

   public int height() {
      return this.height;
   }

   public int[] argb() {
      return this.argb;
   }

   public int version() {
      return this.version;
   }

   public void repainted() {
      this.version++;
   }

   public Picture shrink(int newWidth, int newHeight) {
      return this.crop(0.0, 0.0, this.width, this.height, newWidth, newHeight);
   }

   public Picture fill(int newWidth, int newHeight) {
      return this.fill((double)newWidth / newHeight, newWidth, newHeight);
   }

   private Picture fill(double wanted, int newWidth, int newHeight) {
      double given = (double)this.width / this.height;
      double partWidth = wanted > given ? this.width : this.height * wanted;
      double partHeight = wanted > given ? this.width / wanted : this.height;
      return this.crop((this.width - partWidth) / 2.0, (this.height - partHeight) / 2.0, partWidth, partHeight, newWidth, newHeight);
   }

   public Picture fillBlocks(int fieldWidth, int fieldHeight, int block) {
      double wanted = (double)fieldWidth / fieldHeight;
      return this.fill(wanted, (fieldWidth + block - 1) / block, (fieldHeight + block - 1) / block);
   }

   private Picture crop(double left, double top, double partWidth, double partHeight, int newWidth, int newHeight) {
      int[] result = new int[newWidth * newHeight];

      for (int y = 0; y < newHeight; y++) {
         int y0 = (int)Math.floor(top + y * partHeight / newHeight);
         int y1 = Math.max(y0 + 1, (int)Math.floor(top + (y + 1) * partHeight / newHeight));

         for (int x = 0; x < newWidth; x++) {
            int x0 = (int)Math.floor(left + x * partWidth / newWidth);
            int x1 = Math.max(x0 + 1, (int)Math.floor(left + (x + 1) * partWidth / newWidth));
            result[y * newWidth + x] = this.average(x0, y0, x1, y1);
         }
      }

      return new Picture(newWidth, newHeight, result);
   }

   private int average(int x0, int y0, int x1, int y1) {
      long alpha = 0L;
      long red = 0L;
      long green = 0L;
      long blue = 0L;
      int count = 0;

      for (int y = y0; y < Math.min(y1, this.height); y++) {
         for (int x = x0; x < Math.min(x1, this.width); x++) {
            int color = this.argb[y * this.width + x];
            int a = color >>> 24;
            alpha += a;
            red += (color >> 16 & 0xFF) * a;
            green += (color >> 8 & 0xFF) * a;
            blue += (color & 0xFF) * a;
            count++;
         }
      }

      return alpha == 0L
         ? 0
         : Math.round((float)alpha / count) << 24
            | Math.round((float)red / (float)alpha) << 16
            | Math.round((float)green / (float)alpha) << 8
            | Math.round((float)blue / (float)alpha);
   }
}
