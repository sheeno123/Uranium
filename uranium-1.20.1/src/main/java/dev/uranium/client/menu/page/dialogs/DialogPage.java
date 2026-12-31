package dev.uranium.client.menu.page.dialogs;

import dev.uranium.client.menu.layout.Arrangement;
import dev.uranium.client.menu.layout.Message;
import dev.uranium.client.menu.page.Buttons;
import dev.uranium.client.menu.page.Make;
import dev.uranium.client.menu.page.Page;
import dev.uranium.client.menu.page.Words;
import dev.uranium.client.menu.widget.MenuItem;
import dev.uranium.client.menu.widget.MessageText;
import dev.uranium.client.menu.widget.Sound;
import dev.uranium.client.menu.widget.Toggle;
import dev.uranium.client.menu.widget.Widget;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractStringWidget;
import net.minecraft.client.gui.components.Checkbox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.AlertScreen;
import net.minecraft.client.gui.screens.BackupConfirmScreen;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.DatapackLoadFailureScreen;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.ErrorScreen;
import net.minecraft.client.gui.screens.SymlinkWarningScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.SafetyScreen;
import net.minecraft.client.gui.screens.multiplayer.WarningScreen;
import dev.uranium.client.menu.page.KeyEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

public final class DialogPage extends Page {
   private final Screen original;
   private final String text;
   private List<AbstractButton> buttons;
   private List<String> labels = List.of();

   private DialogPage(Screen original, String text) {
      super(original.getTitle(), null);
      this.original = original;
      this.text = text;
      this.buttons = Buttons.of(original);
      this.labels = labelsOf(this.buttons);
   }

   public static boolean isDialog(Screen screen) {
      return textOf(screen) != null;
   }

   public static @Nullable Screen instead(Screen screen) {
      DialogPage page = new DialogPage(screen, textOf(screen).getString());
      return !page.buttons.isEmpty() && screen.children().stream().allMatch(DialogPage::isKnown) ? page : null;
   }

   private static boolean isKnown(GuiEventListener child) {
      return child instanceof AbstractButton || child instanceof AbstractStringWidget;
   }

   private static @Nullable Component textOf(Screen screen) {
      Class<?> type = screen.getClass();
      if (type == ConfirmScreen.class) {
         return ((ConfirmScreen)screen).message;
      } else if (type == AlertScreen.class) {
         return ((AlertScreen)screen).messageText;
      } else if (type == ErrorScreen.class) {
         return ((ErrorScreen)screen).message;
      } else if (type == BackupConfirmScreen.class) {
         return ((BackupConfirmScreen)screen).description;
      } else if (type == DisconnectedScreen.class) {
         return ((DisconnectedScreen)screen).reason;
      } else if (type == SafetyScreen.class) {
         return ((WarningScreen)screen).content;
      } else if (type == SymlinkWarningScreen.class) {
         return Component.translatable("symlink_warning.message");
      } else if (type == DatapackLoadFailureScreen.class) {
         return Component.empty();
      } else {
         return null;
      }
   }

   @Override
   protected Screen vanilla() {
      return this.original;
   }

   @Override
   protected String heading() {
      String title = Words.large(this.getTitle().getString());
      return this.fits(title) ? title : "";
   }

   @Override
   protected Arrangement content() {
      List<Widget> rows = new ArrayList<>();

      for (AbstractButton button : this.buttons) {
         if (button instanceof Checkbox box) {
            String label = box.getMessage().getString();
            rows.add(new Toggle(label, label, Make.onOrOff(), box::selected, on -> Buttons.press(box)));
         }
      }

      return new Message(new MessageText(this.heading().isEmpty() ? plain(this.getTitle().getString()) : "", plain(this.text)), rows);
   }

   private static String plain(String text) {
      return ChatFormatting.stripFormatting(text);
   }

   @Override
   protected List<MenuItem> footer() {
      List<MenuItem> items = new ArrayList<>();

      for (AbstractButton button : this.buttons) {
         if (!(button instanceof Checkbox)) {
            MenuItem item = new MenuItem("button." + items.size(), button.getMessage().getString(), () -> {
               this.menu.play(Sound.PRESS);
               Buttons.press(button);
            }).usableWhen(() -> button.active);
            
            items.add(item);
         }
      }

      return items;
   }

   @Override
   public void added() {
      this.original.added();
      super.added();
      this.menu.focusQuietly("button." + this.harmless());
   }

   private int harmless() {
      List<AbstractButton> buttons = this.buttons.stream().filter(button -> !(button instanceof Checkbox)).toList();

      for (int i = 0; i < buttons.size(); i++) {
         if (buttons.get(i).getMessage().equals(CommonComponents.GUI_BACK) || buttons.get(i).getMessage().equals(CommonComponents.GUI_CANCEL)) {
            return i;
         }
      }

      return buttons.size() - 1;
   }

   @Override
   public void removed() {
      super.removed();
      this.original.removed();
   }

   @Override
   protected void repositionElements() {
      super.repositionElements();
      this.rebuild();
   }

   @Override
   public void tick() {
      this.original.tick();
      List<String> now = labelsOf(this.buttons);
      if (!now.equals(this.labels)) {
         this.labels = now;
         this.rebuild();
      }
   }

   private static List<String> labelsOf(List<AbstractButton> buttons) {
      return buttons.stream().map(button -> button.getMessage().getString()).toList();
   }

   @Override
   protected void escape(KeyEvent event) {
      this.original.keyPressed(event.input(), event.scancode(), event.modifiers());
   }

   @Override
   public Component getNarrationMessage() {
      return this.original.getNarrationMessage();
   }

   @Override
   public boolean isPauseScreen() {
      return this.original.isPauseScreen();
   }
}
