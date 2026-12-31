package dev.uranium.client.menu.page.options;

import net.minecraft.util.Mth;
import dev.uranium.client.menu.page.Make;
import dev.uranium.client.menu.page.Words;
import dev.uranium.client.menu.widget.Cycle;
import dev.uranium.client.menu.widget.Slider;
import dev.uranium.client.menu.widget.Toggle;
import dev.uranium.client.menu.widget.Widget;
import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleFunction;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.function.ToDoubleFunction;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.OptionInstance.CycleableValueSet;
import net.minecraft.client.OptionInstance.IntRangeBase;
import net.minecraft.client.OptionInstance.SliderableValueSet;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.locale.Language;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import org.jetbrains.annotations.Nullable;

final class Settings {
   private static final double PATIENCE = 0.6;
   private final Minecraft game = Minecraft.getInstance();
   private final List<Settings.Later<?>> later = new ArrayList<>();

   void advance(double seconds) {
      for (int i = 0; i < this.later.size(); i++) {
         Settings.Later<?> one = this.later.get(i);
         one.waited += seconds;
         if (one.waited >= 0.6) {
            one.apply();
         }
      }
   }

   void finish() {
      this.later.forEach(Settings.Later::apply);
   }

   private static <T> void change(OptionInstance<T> option, T value) {
      option.set(value);
      Minecraft.getInstance().getSoundManager().stop(SoundEvents.UI_BUTTON_CLICK.value().getLocation(), SoundSource.MASTER);
   }

   Toggle toggle(String key, OptionInstance<Boolean> option) {
      return withTip(new Toggle(key, label(key, option), Make.onOrOff(), option::get, on -> {
         change(option, on);
         this.game.options.save();
      }), key, option);
   }

   <T> Cycle cycle(String key, OptionInstance<T> option) {
      return this.cycle(key, option, null, () -> valuesOf(option), value -> gameText(option, value));
   }

   <T> Cycle cycle(String key, OptionInstance<T> option, T off) {
      return this.cycle(key, option, off, () -> valuesOf(option), value -> gameText(option, value));
   }

   <T> Cycle cycle(String key, OptionInstance<T> option, List<T> values) {
      return this.cycle(key, option, null, () -> values, value -> Words.afterColon(gameText(option, value)));
   }

   <T> Cycle cycle(String key, final OptionInstance<T> option, final @Nullable T off, final Supplier<List<T>> values, final Function<T, String> text) {
      return withTip(new Cycle(key, label(key, option), new Cycle.Setting() {
         @Override
         public String text() {
            return text.apply(option.get());
         }

         @Override
         public boolean isOff() {
            return option.get().equals(off);
         }

         @Override
         public void step(int direction) {
            Settings.change(option, Make.next(values.get(), option.get(), direction));
            Settings.this.game.options.save();
         }
      }), key, option);
   }

   static <T> List<T> valuesOf(OptionInstance<T> option) {
      if (option.values() instanceof CycleableValueSet<T> values) {
         return values.valueListSupplier().getSelectedList();
      } else {
         throw new IllegalArgumentException(option + " has no list of values");
      }
   }

   <T> Slider slider(String key, OptionInstance<T> option, Settings.Scale<T> scale) {
      return this.slider(key, option, scale, null);
   }

   <T> Slider slider(String key, final OptionInstance<T> option, final Settings.Scale<T> scale, final @Nullable DoubleFunction<String> text) {
      final boolean atOnce = true;
      final Settings.Later<T> waiting = new Settings.Later<>(option);
      if (!atOnce) {
         this.later.add(waiting);
      }

      return withTip(new Slider(key, label(key, option), scale.steps(), new Slider.Setting() {
         @Override
         public double fraction() {
            return scale.fraction(waiting.get());
         }

         @Override
         public void set(double fraction) {
            if (atOnce) {
               Settings.change(option, scale.at(fraction));
            } else {
               waiting.wanted = scale.at(fraction);
               waiting.waited = 0.0;
            }
         }

         @Override
         public String text() {
            T value = waiting.get();
            return text == null ? Words.afterColon(Settings.gameText(option, value)) : text.apply(scale.toNumber.applyAsDouble(value));
         }
      }), key, option);
   }

   Slider percent(String key, OptionInstance<Double> option) {
      return this.slider(key, option, Settings.Scale.percent(5), Settings::percentOrOff);
   }

   private static String label(String key, OptionInstance<?> option) {
      if (Words.areOurs()) {
         return I18n.get(key);
      }

      String caption = option.toString();
      return caption.matches("\\w+(\\.\\w+)+") ? Words.beforeColon(textOf(option)) : caption;
   }

   static <T> String textOf(OptionInstance<T> option) {
      return gameText(option, option.get());
   }

   static <T> String gameText(OptionInstance<T> option, T value) {
      return option.toString.apply(value).getString();
   }

   private static <T, W extends Widget> W withTip(W widget, String key, OptionInstance<T> option) {
      if (Language.getInstance().has(key + ".tip")) {
         if (Words.areOurs()) {
            widget.withTip(I18n.get(key + ".tip"));
         } else {
            widget.withTip(() -> {
               Tooltip tooltip = option.tooltip.apply(option.get());
               return tooltip == null ? "" : tooltip.message.getString();
            });
         }
      }

      return widget;
   }

   static DoubleFunction<String> counted(String key, OptionInstance<Integer> option) {
      return number -> Words.areOurs() ? Words.ours(key, (int)number) : Words.afterColon(gameText(option, (int)number));
   }

   static String seconds(double number) {
      return (number == Math.rint(number) ? String.valueOf((long)number) : String.valueOf(Math.round(number * 100.0) / 100.0)) + "s";
   }

   static String percent(double number) {
      return Math.round(number) + "%";
   }

   static String percentOrOff(double number) {
      return Math.round(number) == 0L ? Make.off() : percent(number);
   }

   private static final class Later<T> {
      private final OptionInstance<T> option;
      private @Nullable T wanted;
      private double waited;

      private Later(OptionInstance<T> option) {
         this.option = option;
      }

      private T get() {
         return this.wanted == null ? this.option.get() : this.wanted;
      }

      private void apply() {
         if (this.wanted != null) {
            T value = this.wanted;
            this.wanted = null;
            Settings.change(this.option, value);
         }
      }
   }

   record Scale<T>(double min, double max, double step, ToDoubleFunction<T> toNumber, DoubleFunction<T> toValue) {
      static Settings.Scale<Integer> whole(int min, int max, int step) {
         return new Settings.Scale<>(min, max, step, Integer::doubleValue, number -> (int)number);
      }

      static Settings.Scale<Integer> whole(OptionInstance<Integer> option) {
         IntRangeBase range = (IntRangeBase)option.values();
         return whole(range.minInclusive(), range.maxInclusive(), 1);
      }

      static Settings.Scale<Double> percent(int step) {
         return from0To1(0.0, 100.0, step);
      }

      static Settings.Scale<Double> from0To1(double min, double max, double step) {
         return new Settings.Scale<>(min, max, step, value -> min + value * (max - min), number -> (number - min) / (max - min));
      }

      static Settings.Scale<Double> number(double min, double max, double step) {
         return new Settings.Scale<>(min, max, step, value -> value, number -> number);
      }

      int steps() {
         return (int)Math.round((this.max - this.min) / this.step);
      }

      double fraction(T value) {
         return Mth.clamp((this.toNumber.applyAsDouble(value) - this.min) / (this.max - this.min), 0.0, 1.0);
      }

      T at(double fraction) {
         return this.toValue.apply(Math.round((this.min + Math.round(fraction * this.steps()) * this.step) * 1000000.0) / 1000000.0);
      }
   }
}
