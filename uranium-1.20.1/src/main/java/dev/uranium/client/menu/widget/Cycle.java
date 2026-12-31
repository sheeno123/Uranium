package dev.uranium.client.menu.widget;

public final class Cycle extends Widget {
   private static final int ARROWS = 18;
   private final Cycle.Setting setting;

   public Cycle(String id, String label, Cycle.Setting setting) {
      super(id, label);
      this.setting = setting;
   }

   public boolean isOff() {
      return this.setting.isOff();
   }

   @Override
   protected String readValue() {
      return this.setting.text();
   }

   @Override
   protected int roomBesideValue() {
      return 18;
   }

   @Override
   public void use(Host host) {
      this.step(host, 1);
   }

   @Override
   public void useBackwards(Host host) {
      this.step(host, -1);
   }

   @Override
   public boolean step(Host host, int direction) {
      if (this.refuses(host)) {
         return true;
      }

      this.setting.step(direction);
      host.changed(this, Sound.CYCLE);
      return true;
   }

   public interface Setting {
      String text();

      boolean isOff();

      void step(int var1);
   }
}
