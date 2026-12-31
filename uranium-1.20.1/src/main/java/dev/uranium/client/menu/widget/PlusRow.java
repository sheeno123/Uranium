package dev.uranium.client.menu.widget;

public final class PlusRow extends Widget {
   private static final int PLUS = 10;
   private final Runnable action;

   public PlusRow(String id, String label, Runnable action) {
      super(id, label);
      this.action = action;
   }

   @Override
   protected int roomBesideValue() {
      return 10;
   }

   @Override
   public void use(Host host) {
      host.clearNotice();
      this.action.run();
   }
}
