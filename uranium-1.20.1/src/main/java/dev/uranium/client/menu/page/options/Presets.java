package dev.uranium.client.menu.page.options;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

record Presets(List<Presets.Part<?>> parts, int count) {
   static final int CUSTOM = -1;

   int current() {
      for (int preset = 0; preset < this.count; preset++) {
         int wanted = preset;
         if (this.parts.stream().allMatch(part -> part.matches(wanted))) {
            return preset;
         }
      }

      return -1;
   }

   void step(int direction) {
      int now = this.current();
      int next = now == -1 ? (direction > 0 ? 0 : this.count - 1) : Math.floorMod(now + direction, this.count);
      this.parts.forEach(part -> part.apply(next));
   }

   record Part<T>(Supplier<T> now, Consumer<T> change, List<T> values) {
      private boolean matches(int preset) {
         return this.values.get(preset).equals(this.now.get());
      }

      private void apply(int preset) {
         if (!this.matches(preset)) {
            this.change.accept(this.values.get(preset));
         }
      }
   }
}
