package dev.uranium.client.menu.page.options;

import dev.uranium.client.menu.page.Words;
import dev.uranium.client.menu.widget.Widget;
import java.util.List;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.ChatOptionsScreen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.world.entity.player.ChatVisiblity;
import org.jetbrains.annotations.Nullable;

public final class ChatPage extends SettingsPage {
   public ChatPage(@Nullable Screen parent) {
      super("uranium.chat", "options.chat.title", parent);
   }

   @Override
   protected Screen vanilla() {
      return new ChatOptionsScreen(this.parent, this.options);
   }

   @Override
   protected void addRows(List<Widget> rows) {
      rows.add(this.settings.cycle("uranium.chat.shown", this.options.chatVisibility(), ChatVisiblity.HIDDEN));
      rows.add(this.settings.percent("uranium.chat.text_size", this.options.chatScale()));
      rows.add(this.settings.slider("uranium.chat.opacity", this.options.chatOpacity(), Settings.Scale.from0To1(10.0, 100.0, 5.0), Settings::percent));
      rows.add(this.settings.percent("uranium.chat.background", this.options.textBackgroundOpacity()));
      rows.add(this.settings.cycle("uranium.access.background_for", this.options.backgroundForChatOnly()));
      rows.add(this.settings.toggle("uranium.chat.colors", this.options.chatColors()));
      rows.add(this.settings.slider("uranium.chat.width", this.options.chatWidth(), Settings.Scale.from0To1(40.0, 320.0, 10.0), ChatPage::pixels));
      rows.add(this.settings.slider("uranium.chat.line_spacing", this.options.chatLineSpacing(), Settings.Scale.percent(5), Settings::percent));
      rows.add(this.settings.slider("uranium.chat.open_height", this.options.chatHeightFocused(), Settings.Scale.from0To1(20.0, 180.0, 10.0), ChatPage::pixels));
      rows.add(
         this.settings.slider("uranium.chat.closed_height", this.options.chatHeightUnfocused(), Settings.Scale.from0To1(20.0, 180.0, 10.0), ChatPage::pixels)
      );
      rows.add(this.settings.slider("uranium.chat.delay", this.options.chatDelay(), Settings.Scale.number(0.0, 6.0, 0.1), ChatPage::delay));
      rows.add(this.settings.toggle("uranium.chat.suggestions", this.options.autoSuggestions()));
      rows.add(this.settings.toggle("uranium.chat.links", this.options.chatLinks()));
      rows.add(this.settings.toggle("uranium.chat.link_prompts", this.options.chatLinksPrompt()));
      rows.add(this.settings.toggle("uranium.chat.hide_names", this.options.hideMatchedNames()));
      rows.add(this.settings.toggle("uranium.chat.secure", this.options.onlyShowSecureChat()));
      rows.add(this.settings.toggle("uranium.chat.debug_info", this.options.reducedDebugInfo()));
   }

   private static String pixels(double number) {
      return Math.round(number) + "px";
   }

   private static String delay(double seconds) {
      return seconds == 0.0 ? Words.afterColon(I18n.get("options.chat.delay_none")) : Settings.seconds(seconds);
   }
}
