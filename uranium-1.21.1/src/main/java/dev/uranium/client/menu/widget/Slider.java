package dev.uranium.client.menu.widget;

import net.minecraft.util.Mth;
public final class Slider extends Widget {
   private static final int CELL = 6;
   private static final int FEW_STEPS = 8;
   private final Slider.Setting setting;
   private final int steps;

   public Slider(String id, String label, int steps, Slider.Setting setting) {
      super(id, label);
      this.steps = steps;
      this.setting = setting;
   }

   @Override
   public int rowHeight() {
      return 17;
   }

   @Override
   public boolean isTall() {
      return true;
   }

   @Override
   protected String readValue() {
      return this.setting.text();
   }

   public double fraction() {
      return this.setting.fraction();
   }

   public int cells() {
      return this.steps <= 8 ? this.steps : Math.min(this.steps, (this.width() + 2) / 6);
   }

   public int litCells() {
      double fraction = this.setting.fraction();
      int cells = this.cells();
      int lit = (int)Math.round(fraction * cells);
      return cells == this.steps ? lit : (fraction > 0.0 ? Math.max(1, lit) : 0);
   }

   @Override
   public boolean step(Host host, int direction) {
      double exact = this.setting.fraction() * this.steps;
      double next = direction > 0 ? Math.floor(exact + 1.0E-6) + 1.0 : Math.ceil(exact - 1.0E-6) - 1.0;
      this.set(host, next / this.steps);
      return true;
   }

   public void drag(Host host, double place) {
      this.set(host, (double)Math.round(Mth.clamp(place, 0.0, 1.0) * this.steps) / this.steps);
   }

   private void set(Host host, double fraction) {
      double target = Mth.clamp(fraction, 0.0, 1.0);
      if (target != this.setting.fraction()) {
         this.setting.set(target);
         host.changed(this, Sound.slide(target));
      }
   }

   public interface Setting {
      double fraction();

      void set(double var1);

      String text();
   }
}
