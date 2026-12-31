package dev.uranium.client.menu.page.options;

import dev.uranium.client.menu.widget.Slider;
import dev.uranium.client.view.GuiSize;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;

final class GuiSizeSlider implements Slider.Setting {
   private final int step;
   private final int most;

   GuiSizeSlider() {
      this(Minecraft.getInstance().getWindow().calculateScale(0, Minecraft.getInstance().isEnforceUnicode()), Minecraft.getInstance().isEnforceUnicode());
   }

   GuiSizeSlider(int largest, boolean onlyWhole) {
      this.step = onlyWhole ? 20 : 1;
      this.most = largest * 20;
   }

   int steps() {
      return Math.max(1, (this.most - 20) / this.step);
   }

   int at(double fraction) {
      int place = (int)Math.round(fraction * this.steps());
      return place == this.steps() ? 0 : 20 + place * this.step;
   }

   double fractionOf(int parts) {
      return parts != 0 && parts < this.most ? (double)(parts - 20) / (this.steps() * this.step) : 1.0;
   }

   String textOf(int parts, String auto) {
      return parts == 0 ? auto + " (" + times(this.most) + ")" : times(parts);
   }

   private static String times(int parts) {
      double size = parts / 20.0;
      return (size == Math.rint(size) ? String.valueOf((int)size) : String.valueOf(size)) + "x";
   }

   private static int parts() {
      return Minecraft.getInstance().options.guiScale().get() == 0 ? 0 : (int)Math.round(GuiSize.now() * 20.0);
   }

   @Override
   public double fraction() {
      return this.fractionOf(parts());
   }

   @Override
   public void set(double fraction) {
      GuiSize.choose(this.at(fraction));
   }

   @Override
   public String text() {
      return this.textOf(parts(), I18n.get("options.guiScale.auto"));
   }
}
