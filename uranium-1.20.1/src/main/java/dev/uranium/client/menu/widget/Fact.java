package dev.uranium.client.menu.widget;

public final class Fact extends Widget {
   private final String text;
   private final double fraction;

   public Fact(String label, String text) {
      this(label, text, -1.0);
   }

   private Fact(String label, String text, double fraction) {
      super("fact." + label, label);
      this.text = text;
      this.fraction = fraction;
   }

   public static Fact progress(String label, double fraction) {
      return new Fact(label, Math.round(fraction * 100.0) + "%", fraction);
   }

   public double fraction() {
      return this.fraction;
   }

   @Override
   protected String readValue() {
      return this.text;
   }

   @Override
   public boolean canFocus() {
      return false;
   }
}
