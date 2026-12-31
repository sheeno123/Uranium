package dev.uranium.client.menu.widget;

import dev.uranium.client.menu.text.Lines;
import dev.uranium.client.menu.text.TextWidth;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import org.jetbrains.annotations.Nullable;

public final class WardrobeEntry extends Widget {
   public static final int TEXT_X = 27;
   private static final int BESIDE_NAME = 13;
   private static final int SPARKS = 12;
   private final String description;
   private Supplier<@Nullable Picture> icon;
   private final BooleanSupplier worn;
   private final Runnable wear;
   private BooleanSupplier hidden = () -> false;

   public WardrobeEntry(String id, String name, String description, @Nullable Picture icon, BooleanSupplier worn, Runnable wear) {
      super(id, name);
      this.description = description;
      this.icon = () -> icon;
      this.worn = worn;
      this.wear = wear;
   }

   public WardrobeEntry orWhile(BooleanSupplier hidden) {
      this.hidden = hidden;
      return this;
   }

   public WardrobeEntry withIcon(Supplier<@Nullable Picture> icon) {
      this.icon = icon;
      return this;
   }

   public @Nullable Picture icon() {
      return this.icon.get();
   }

   public boolean isWorn() {
      return this.worn.getAsBoolean();
   }

   @Override
   public int rowHeight() {
      return 20;
   }

   @Override
   protected String readValue() {
      return this.description;
   }

   @Override
   protected void fit(TextWidth font) {
      int room = this.width() - 27;
      this.setShown(Lines.clip(this.label(), room - 13, font), Lines.clip(this.value(), room, font), font);
   }

   @Override
   public void use(Host host) {
      if (this.isWorn() && !this.hidden.getAsBoolean()) {
         this.flash();
      } else {
         this.wear.run();
         host.changed(this, Sound.WEAR);
      }

      host.burst(this.right() - 3, this.y() + 5, 12);
   }
}
