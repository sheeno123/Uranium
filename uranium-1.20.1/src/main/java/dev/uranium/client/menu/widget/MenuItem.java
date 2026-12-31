package dev.uranium.client.menu.widget;

import java.util.function.BooleanSupplier;
import org.jetbrains.annotations.Nullable;

public final class MenuItem extends Widget {
   private static final int ALONE_TRAVEL = 54;
   private static final int PAIRED_TRAVEL = 14;
   private static final int SPARKS = 14;
   private final Runnable action;
   private BooleanSupplier usable = () -> true;
   private @Nullable Runnable explanation;
   private boolean paired;

   public MenuItem(String id, String label, Runnable action) {
      super(id, label);
      this.action = action;
   }

   public MenuItem usableWhen(BooleanSupplier usable) {
      this.usable = usable;
      return this;
   }

   public MenuItem orExplain(Runnable explanation) {
      this.explanation = explanation;
      return this;
   }

   public boolean isUsable() {
      return this.usable.getAsBoolean();
   }

   @Override
   public int rowHeight() {
      return 8;
   }

   public void setPaired(boolean paired) {
      this.paired = paired;
   }

   @Override
   public int dotTravel() {
      return this.paired ? 14 : 54;
   }

   @Override
   protected int reachSideways() {
      return this.paired ? 18 : 34;
   }

   @Override
   protected int reachUpAndDown() {
      return 8;
   }

   @Override
   public void use(Host host) {
      if (!this.isUsable()) {
         if (this.explanation == null) {
            host.play(Sound.ERROR);
         } else {
            this.explanation.run();
         }
      } else {
         host.burst(this.x() + this.width() / 2.0, this.y() + 4, 14);
         host.clearNotice();
         this.action.run();
      }
   }
}
