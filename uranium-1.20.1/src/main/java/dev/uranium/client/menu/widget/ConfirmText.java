package dev.uranium.client.menu.widget;

import dev.uranium.client.menu.text.Lines;
import dev.uranium.client.menu.text.TextWidth;
import java.util.List;

public final class ConfirmText extends Widget {
   public static final int LINE = 12;
   public static final int SENTENCE_Y = 16;
   private final String sentence;
   private List<String> lines = List.of();

   public ConfirmText(String name, String sentence) {
      super("confirm", name);
      this.sentence = sentence;
   }

   public int wrap(int width, TextWidth font) {
      this.lines = Lines.paragraphs(this.sentence, width, font);
      return 16 + Math.max(1, this.lines.size()) * 12 + 2;
   }

   public List<String> lines() {
      return this.lines;
   }

   @Override
   protected String readValue() {
      return this.sentence;
   }

   @Override
   protected void fit(TextWidth font) {
      this.setShown(Lines.clip(this.label(), this.width(), font), Lines.clip(this.sentence, this.width(), font), font);
   }

   @Override
   public boolean canFocus() {
      return false;
   }
}
