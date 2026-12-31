package dev.uranium.client.menu.widget;

import dev.uranium.client.menu.text.Lines;
import dev.uranium.client.menu.text.TextWidth;
import java.util.function.IntPredicate;
import org.jetbrains.annotations.Nullable;

public final class PackEntry extends Widget {
   public static final int TEXT_X = 31;
   private static final int BESIDE_NAME = 10;
   private final String description;
   private final @Nullable Picture icon;
   private final boolean active;
   private final Runnable toggle;
   private @Nullable IntPredicate mover;

   public PackEntry(String id, String name, String description, @Nullable Picture icon, boolean active, Runnable toggle) {
      super(id, name);
      this.description = description;
      this.icon = icon;
      this.active = active;
      this.toggle = toggle;
   }

   public PackEntry movedBy(IntPredicate mover) {
      this.mover = mover;
      return this;
   }

   public boolean isMovable() {
      return this.mover != null;
   }

   public boolean move(int direction) {
      return this.mover != null && this.mover.test(direction);
   }

   public @Nullable Picture icon() {
      return this.icon;
   }

   public boolean isActive() {
      return this.active;
   }

   @Override
   public int rowHeight() {
      return 24;
   }

   @Override
   protected String readValue() {
      return this.description;
   }

   @Override
   protected void fit(TextWidth font) {
      int room = this.width() - 31;
      this.setShown(Lines.clip(this.label(), room - 10, font), Lines.clip(this.value(), room, font), font);
   }

   @Override
   public void use(Host host) {
      this.toggle.run();
   }
}
