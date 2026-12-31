package dev.uranium.client.menu.widget;

import dev.uranium.client.menu.text.Lines;
import dev.uranium.client.menu.text.TextWidth;
import java.util.List;

public final class MessageText extends Widget {
   public static final int LINE = 12;
   private static final int AFTER_HEADLINE = 6;
   private final String text;
   private List<String> headline = List.of();
   private List<String> lines = List.of();

   public MessageText(String headline, String text) {
      super("message", headline);
      this.text = text;
   }

   public int wrap(int width, TextWidth font) {
      this.headline = Lines.paragraphs(this.label(), width, font);
      this.lines = Lines.paragraphs(this.text, width, font);
      return this.textY() + this.lines.size() * 12;
   }

   public List<String> headline() {
      return this.headline;
   }

   public List<String> lines() {
      return this.lines;
   }

   public int textY() {
      return this.headline.isEmpty() ? 0 : this.headline.size() * 12 + 6;
   }

   @Override
   protected String readValue() {
      return this.text;
   }

   @Override
   protected void fit(TextWidth font) {
   }

   @Override
   public boolean canFocus() {
      return false;
   }
}
