package dev.uranium.client.menu.widget;

public final class FigureView extends Widget {
   public static final int WIDTH = 158;
   public static final int HEIGHT = 196;
   public static final int LOW_HEIGHT = 150;
   private final String name;
   private final Figure figure;

   public FigureView(String name, Figure figure) {
      super("figure", "");
      this.name = name;
      this.figure = figure;
   }

   public String name() {
      return this.name;
   }

   public Figure figure() {
      return this.figure;
   }

   @Override
   public boolean canFocus() {
      return false;
   }

   public boolean contains(double x, double y) {
      return x >= this.x() && x < this.right() && y >= this.y() && y < this.bottom();
   }
}
