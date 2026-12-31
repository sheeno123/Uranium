package dev.uranium.client.menu.widget;

public final class Heading extends Widget {
   public Heading(String label) {
      super("heading." + label, label);
   }

   @Override
   public boolean canFocus() {
      return false;
   }
}
