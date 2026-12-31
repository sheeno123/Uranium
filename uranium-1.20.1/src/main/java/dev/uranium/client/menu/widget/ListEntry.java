package dev.uranium.client.menu.widget;

import dev.uranium.client.menu.text.Lines;
import dev.uranium.client.menu.text.TextWidth;
import java.util.function.BooleanSupplier;
import org.jetbrains.annotations.Nullable;

public final class ListEntry extends Widget {
   public static final int TEXT_X = 27;
   public static final int PICTURE = 20;
   private static final int BESIDE_NAME = 20;
   private final ListEntry.Subject subject;
   private final BooleanSupplier chosen;
   private final Runnable choose;
   private final Runnable open;

   public ListEntry(String id, ListEntry.Subject subject, BooleanSupplier chosen, Runnable choose, Runnable open) {
      super(id, subject.name());
      this.subject = subject;
      this.chosen = chosen;
      this.choose = choose;
      this.open = open;
   }

   public ListEntry.Subject subject() {
      return this.subject;
   }

   public boolean isChosen() {
      return this.chosen.getAsBoolean();
   }

   @Override
   public int rowHeight() {
      return 20;
   }

   @Override
   protected String readValue() {
      return this.subject.detail();
   }

   @Override
   protected void fit(TextWidth font) {
      int room = this.width() - 27;
      this.setShown(Lines.clip(this.label(), room - 20, font), Lines.clip(this.value(), room, font), font);
   }

   @Override
   public void use(Host host) {
      if (this.isChosen()) {
         this.open.run();
      } else {
         this.choose.run();
         host.changed(this, Sound.CYCLE);
      }
   }

   public interface Server extends ListEntry.Subject {
      long ping();

      boolean isWaiting();

      double sinceAsked();

      double sinceAnswer();
   }

   public interface Subject {
      String name();

      String detail();

      @Nullable Picture picture();
   }
}
