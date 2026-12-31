package dev.uranium.client.menu.layout;

import net.minecraft.util.Mth;
public record Frame(int width, int height) {
   private static final int TITLE_AND_GAP = 36;
   private static final int BELOW_VIEW = 52;
   private static final int TWO_COLUMNS_FROM = 420;
   public static final int COLUMN_GAP = 30;
   public static final int FOOTER_GAP = 60;

   public int centreX() {
      return this.width >> 1;
   }

   public int centreY() {
      return this.height >> 1;
   }

   public int top() {
      return (int)Math.round(Mth.clamp(this.height * 0.085, 18.0, 60.0));
   }

   public int viewTop() {
      return this.top() + 36;
   }

   public int viewBottom() {
      return this.height - 52;
   }

   public int viewHeight() {
      return this.viewBottom() - this.viewTop();
   }

   public int footerY() {
      return this.height - 24;
   }

   public int tipY() {
      return this.height - 42;
   }

   public int logoY() {
      return this.centreY() - 90;
   }

   public boolean hasTwoColumns() {
      return this.width >= 420;
   }

   public int columnWidth() {
      return this.hasTwoColumns() ? Math.min(190, this.width - 76 >> 1) : Math.min(230, this.width - 44);
   }

   public int leftColumn() {
      return this.hasTwoColumns() ? this.centreX() - this.columnWidth() - 15 : this.onlyColumn();
   }

   public int rightColumn() {
      return this.hasTwoColumns() ? this.centreX() + 15 : this.onlyColumn();
   }

   public int onlyColumn() {
      return (int)Math.floor(this.centreX() - this.columnWidth() / 2.0);
   }
}
