package dev.uranium.client.menu.page.options;

import dev.uranium.client.menu.widget.Widget;
import java.util.List;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.controls.ControlsScreen;
import org.jetbrains.annotations.Nullable;

public final class ControlsPage extends SettingsPage {
   private static final Settings.Scale<Double> SCROLLING = new Settings.Scale<>(
      -200.0, 100.0, 10.0, times -> Math.log10(times) * 100.0, number -> Math.pow(10.0, (number + 0.5) / 100.0)
   );

   public ControlsPage(@Nullable Screen parent) {
      super("uranium.controls", "controls.title", parent);
   }

   @Override
   protected Screen vanilla() {
      return new ControlsScreen(this.parent, this.options);
   }

   @Override
   protected void addRows(List<Widget> rows) {
      rows.add(this.settings.slider("uranium.controls.sensitivity", this.options.sensitivity(), Settings.Scale.from0To1(0.0, 200.0, 1.0), Settings::percent));
      rows.add(this.settings.slider("uranium.controls.scrolling", this.options.mouseWheelSensitivity(), SCROLLING, ControlsPage::times));
      rows.add(this.settings.cycle("uranium.controls.sneak", this.options.toggleCrouch()));
      rows.add(this.settings.cycle("uranium.controls.sprint", this.options.toggleSprint()));
      rows.add(this.settings.toggle("uranium.controls.auto_jump", this.options.autoJump()));
      rows.add(this.settings.toggle("uranium.controls.invert_y", this.options.invertYMouse()));
      rows.add(this.settings.toggle("uranium.controls.discrete", this.options.discreteMouseScroll()));
      rows.add(this.settings.toggle("uranium.controls.operator_items", this.options.operatorItemsTab()));
   }

   private static String times(double number) {
      double times = Math.round(Math.pow(10.0, Math.round(number) / 100.0) * 100.0) / 100.0;
      return (times == Math.rint(times) ? String.valueOf((long)times) : String.valueOf(times)) + "x";
   }
}
