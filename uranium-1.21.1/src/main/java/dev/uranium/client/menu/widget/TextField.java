package dev.uranium.client.menu.widget;

import net.minecraft.util.Mth;
import dev.uranium.client.menu.text.Lines;
import dev.uranium.client.menu.text.TextWidth;
import java.util.function.Consumer;
import java.util.function.IntPredicate;

public final class TextField extends Widget {
   private static final int BESIDE_TEXT = 14;
   private static final int CELL = 6;
   private final int longest;
   private int fullAt;
   private final String placeholder;
   private final IntPredicate allowed;
   private final Consumer<String> changed;
   private String text;
   private boolean editing;
   private int cursor;
   private int shownAfterCursor;
   private Runnable confirmed = () -> {};

   public TextField(String id, String label, String text, int longest, String placeholder, IntPredicate allowed, Consumer<String> changed) {
      super(id, label);
      this.text = text;
      this.cursor = text.length();
      this.longest = longest;
      this.fullAt = longest;
      this.placeholder = placeholder;
      this.allowed = allowed;
      this.changed = changed;
   }

   public TextField fullAt(int letters) {
      this.fullAt = letters;
      return this;
   }

   public TextField onEnter(Runnable confirmed) {
      this.confirmed = confirmed;
      return this;
   }

   public void confirm() {
      this.confirmed.run();
   }

   public static boolean isVisible(int codePoint) {
      return codePoint >= 32 && codePoint != 127 && codePoint != 167 && Character.isDefined(codePoint) && Character.getType(codePoint) != 19;
   }

   public String text() {
      return this.text;
   }

   public boolean isEmpty() {
      return this.text.isEmpty();
   }

   public boolean isEditing() {
      return this.editing;
   }

   public void setEditing(boolean editing) {
      this.editing = editing;
      this.fitAgain();
   }

   public int shownAfterCursor() {
      return this.shownAfterCursor;
   }

   public boolean moveCursor(int letters) {
      int to = (int)Math.max(0L, Math.min(this.length(), (long)this.text.codePointCount(0, this.cursor) + letters));
      int before = this.cursor;
      this.cursor = this.text.offsetByCodePoints(0, to);
      this.fitAgain();
      return this.cursor != before;
   }

   @Override
   public void takeOver(Widget earlier) {
      super.takeOver(earlier);
      if (earlier instanceof TextField field) {
         this.cursor = Math.min(field.cursor, this.text.length());
      }
   }

   @Override
   public int rowHeight() {
      return 17;
   }

   @Override
   public boolean isTall() {
      return true;
   }

   public int cells() {
      return (this.width() + 2) / 6;
   }

   public int litCells() {
      return (int)Math.round(Math.min(1.0, (double)this.length() / this.fullAt) * this.cells());
   }

   private int length() {
      return this.text.codePointCount(0, this.text.length());
   }

   @Override
   protected String readValue() {
      return this.text.isEmpty() ? (this.editing ? "" : this.placeholder) : this.text;
   }

   @Override
   protected void fit(TextWidth font) {
      String label = Lines.clip(this.label(), this.width() * 2 / 3, font);
      int room = this.width() - font.of(label) - 14;
      if (this.editing && !this.text.isEmpty()) {
         String before = Lines.tail(this.text.substring(0, this.cursor), room, font);
         String after = this.text.substring(this.cursor);

         while (!after.isEmpty() && font.of(before + after) > room) {
            after = after.substring(0, after.offsetByCodePoints(after.length(), -1));
         }

         this.setShown(label, before + after, font);
         this.shownAfterCursor = after.isEmpty() ? 0 : this.shownValueWidth() - font.of(before);
      } else {
         this.setShown(label, Lines.tail(this.value(), room, font), font);
         this.shownAfterCursor = 0;
      }
   }

   @Override
   public void use(Host host) {
      if (!this.editing) {
         this.cursor = this.text.length();
      }

      host.edit(this);
   }

   public void type(Host host, String more) {
      StringBuilder longer = new StringBuilder(this.text.substring(0, this.cursor));
      int room = this.longest - this.length();
      int i = 0;

      while (i < more.length() && room > 0) {
         int letter = more.codePointAt(i);
         if (this.allowed.test(letter)) {
            longer.appendCodePoint(letter);
            room--;
         }

         i += Character.charCount(more.codePointAt(i));
      }

      this.change(host, longer.toString(), this.text.substring(this.cursor));
   }

   public void erase(Host host, boolean word) {
      if (this.cursor > 0) {
         int end = this.text.offsetByCodePoints(this.cursor, -1);

         while (word && end > 0 && (this.text.charAt(end - 1) != ' ' || this.text.charAt(end) == ' ')) {
            end--;
         }

         this.change(host, this.text.substring(0, end), this.text.substring(this.cursor));
      }
   }

   private void change(Host host, String before, String after) {
      String text = before + after;
      if (!text.equals(this.text)) {
         this.cursor = before.length();
         this.text = text;
         this.changed.accept(text);
         host.play(Sound.typed(this.length()));
      }
   }
}
