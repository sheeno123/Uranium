package dev.uranium.client.menu.page.options;

import dev.uranium.client.distant.Detail;
import dev.uranium.client.distant.Range;
import dev.uranium.client.distant.Workload;
import dev.uranium.client.menu.page.Words;
import dev.uranium.client.menu.widget.Slider;
import java.util.Locale;
import net.minecraft.client.resources.language.I18n;

final class DistantSettings {
   private DistantSettings() {
   }

   static final class HowFar implements Slider.Setting {
      @Override
      public double fraction() {
         return (double)Range.step() / (Range.steps() - 1);
      }

      @Override
      public void set(double fraction) {
         Range.choose((int)Math.round(fraction * (Range.steps() - 1)));
      }

      @Override
      public String text() {
         return Range.blocks() == 30000000
            ? I18n.get("uranium.quality.range.border")
            : I18n.get("options.chunks", String.format(Locale.ROOT, "%,d", Range.blocks() / 16));
      }
   }

   static final class HowFine implements Slider.Setting {
      @Override
      public double fraction() {
         return (double)Detail.step() / (Detail.steps() - 1);
      }

      @Override
      public void set(double fraction) {
         Detail.choose((int)Math.round(fraction * (Detail.steps() - 1)));
      }

      @Override
      public String text() {
         return I18n.get(switch (Detail.step()) {
            case 0 -> "uranium.quality.detail.0";
            case 1 -> "uranium.quality.detail.1";
            case 2 -> "uranium.quality.detail.2";
            case 3 -> "uranium.quality.detail.3";
            default -> "uranium.quality.detail.4";
         });
      }
   }

   static final class HowMuchWork implements Slider.Setting {
      @Override
      public double fraction() {
         return (double)Workload.step() / (Workload.steps() - 1);
      }

      @Override
      public void set(double fraction) {
         Workload.choose((int)Math.round(fraction * (Workload.steps() - 1)));
      }

      @Override
      public String text() {
         return Workload.percent() + "%";
      }
   }
}
