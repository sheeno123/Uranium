package dev.uranium.client.menu.page;

import dev.uranium.client.menu.widget.Cycle;
import dev.uranium.client.menu.widget.Link;
import dev.uranium.client.menu.widget.PlusRow;
import dev.uranium.client.menu.widget.Toggle;
import dev.uranium.client.menu.widget.Widget;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.CommonComponents;

public final class Make {
   private Make() {
   }

   public static Toggle toggle(String key, String gameKey, BooleanSupplier getter, Toggle.Setter setter) {
      return withTip(new Toggle(key, Words.of(key, gameKey), onOrOff(), getter, setter), key);
   }

   public static Toggle.Words onOrOff() {
      return new Toggle.Words(CommonComponents.OPTION_ON.getString(), off());
   }

   public static String off() {
      return CommonComponents.OPTION_OFF.getString();
   }

   public static <T> Cycle cycle(
      String key, String gameKey, final Supplier<List<T>> values, final Supplier<T> getter, final Consumer<T> setter, final Function<T, String> text
   ) {
      return withTip(new Cycle(key, Words.of(key, gameKey), new Cycle.Setting() {
         @Override
         public String text() {
            return text.apply(getter.get());
         }

         @Override
         public boolean isOff() {
            return false;
         }

         @Override
         public void step(int direction) {
            setter.accept(Make.next(values.get(), getter.get(), direction));
         }
      }), key);
   }

   public static Link link(String key, String gameKey, Runnable action) {
      return withTip(new Link(key, Words.of(key, gameKey), action), key);
   }

   public static PlusRow plus(String key, String gameKey, Runnable action) {
      return new PlusRow(key, Words.of(key, gameKey), action);
   }

   public static <T> T next(List<T> values, T now, int direction) {
      int index = values.indexOf(now);
      return values.get(index < 0 ? (direction > 0 ? 0 : values.size() - 1) : Math.floorMod(index + direction, values.size()));
   }

   public static <W extends Widget> W withTip(W widget, String key) {
      if (Words.areOurs() && Language.getInstance().has(key + ".tip")) {
         widget.withTip(I18n.get(key + ".tip"));
      }

      return widget;
   }
}
