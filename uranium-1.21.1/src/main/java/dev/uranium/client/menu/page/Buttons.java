package dev.uranium.client.menu.page;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.contents.TranslatableContents;

public final class Buttons {
   private Buttons() {
   }

   public static List<AbstractButton> of(Screen screen) {
      if (screen.children().isEmpty()) {
         Minecraft game = Minecraft.getInstance();
         screen.init(game, game.getWindow().getGuiScaledWidth(), game.getWindow().getGuiScaledHeight());
      }

      List<AbstractButton> buttons = new ArrayList<>();

      for (GuiEventListener child : screen.children()) {
         if (child instanceof AbstractButton button) {
            buttons.add(button);
         }
      }

      return buttons;
   }

   public static void press(AbstractButton button) {
      button.onPress();
   }

   public static boolean press(Screen screen, String key) {
      for (AbstractButton button : of(screen)) {
         if (button.getMessage().getContents() instanceof TranslatableContents text && text.getKey().equals(key)) {
            press(button);
            return true;
         }
      }

      return false;
   }
}
