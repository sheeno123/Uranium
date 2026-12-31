package dev.uranium.client.menu.widget;

import java.util.function.BooleanSupplier;

public final class Fold extends Widget {
   private static final int SIGN = 10;
   private final String summary;
   private final BooleanSupplier open;
   private final Runnable turn;

   public Fold(String id, String label, String summary, BooleanSupplier open, Runnable turn) {
      super(id, label);
      this.summary = summary;
      this.open = open;
      this.turn = turn;
   }

   public boolean isOpen() {
      return this.open.getAsBoolean();
   }

   @Override
   protected String readValue() {
      return this.summary;
   }

   @Override
   protected int roomBesideValue() {
      return 10;
   }

   @Override
   public void use(Host host) {
      host.clearNotice();
      this.turn.run();
      host.changed(this, Sound.CYCLE);
   }
}
