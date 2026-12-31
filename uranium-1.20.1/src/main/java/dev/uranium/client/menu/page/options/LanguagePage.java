package dev.uranium.client.menu.page.options;

import dev.uranium.client.menu.layout.Arrangement;
import dev.uranium.client.menu.layout.SingleColumn;
import dev.uranium.client.menu.page.Page;
import dev.uranium.client.menu.widget.Choice;
import dev.uranium.client.menu.widget.MenuItem;
import dev.uranium.client.menu.widget.Sound;
import dev.uranium.client.menu.widget.Widget;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.LanguageSelectScreen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.client.resources.language.LanguageManager;
import net.minecraft.network.chat.CommonComponents;
import org.jetbrains.annotations.Nullable;

public final class LanguagePage extends Page {
   private final LanguageManager languages = this.minecraft.getLanguageManager();
   private String chosen = this.languages.getSelected();

   public LanguagePage(@Nullable Screen parent) {
      super("uranium.language.title", "options.language.title", parent);
   }

   @Override
   protected Screen vanilla() {
      return new LanguageSelectScreen(this.parent, this.minecraft.options, this.languages);
   }

   @Override
   protected Arrangement content() {
      List<Widget> list = new ArrayList<>();
      this.languages
         .getLanguages()
         .forEach(
            (code, language) -> list.add(
               new Choice(code, language.toComponent().getString(), () -> this.chosen.equals(code), () -> this.chosen = code)
                  .withTip(I18n.get("options.languageWarning"))
            )
         );
      return new SingleColumn(list);
   }

   @Override
   protected List<MenuItem> footer() {
      return List.of(new MenuItem("done", CommonComponents.GUI_DONE.getString(), this::apply));
   }

   @Override
   public void added() {
      super.added();
      this.menu.focusQuietly(this.chosen);
   }

   private void apply() {
      this.menu.play(Sound.BACK);
      if (!this.chosen.equals(this.languages.getSelected())) {
         this.languages.setSelected(this.chosen);
         this.minecraft.options.languageCode = this.chosen;
         this.minecraft.options.save();
         this.minecraft.reloadResourcePacks();
      }

      this.onClose();
   }
}
