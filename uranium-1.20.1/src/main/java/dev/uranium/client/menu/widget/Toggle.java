package dev.uranium.client.menu.widget;

import java.util.function.BooleanSupplier;

public final class Toggle extends Widget {
   private static final int BOX_AND_GAP = 13;
   private static final int SPARKS = 9;
   private final BooleanSupplier getter;
   private final Toggle.Setter setter;
   private final Toggle.Words words;

   public Toggle(String id, String label, Toggle.Words words, BooleanSupplier getter, Toggle.Setter setter) {
      super(id, label);
      this.words = words;
      this.getter = getter;
      this.setter = setter;
   }

   public boolean isOn() {
      return this.getter.getAsBoolean();
   }

   @Override
   protected String readValue() {
      return this.isOn() ? this.words.on : this.words.off;
   }

   @Override
   protected int roomBesideValue() {
      return 13;
   }

   @Override
   public void use(Host host) {
      if (!this.refuses(host)) {
         boolean on = !this.isOn();
         this.setter.set(on);
         host.changed(this, on ? Sound.ON : Sound.OFF);
         if (on) {
            host.burst(this.right() - 3, this.y() + 4, 9);
         }
      }
   }

   @FunctionalInterface
   public interface Setter {
      void set(boolean var1);
   }

   public record Words(String on, String off) {
   }
}
