package dev.uranium.client.view;

import dev.uranium.Uranium;
import dev.uranium.module.UraniumMixinPlugin;
import dev.uranium.module.Choices;
import java.io.IOException;
import net.minecraft.client.Minecraft;

public final class GuiSize {
   public static final int PARTS = 20;
   public static final int AUTO = 0;
   private static final String NAME = "gui.size";
   private static final Choices CHOICES = UraniumMixinPlugin.states().choices();
   private static int chosen = CHOICES.number("gui.size", 0);
   /** While the game adapts to the window, and the window is as big as before. */
   public static boolean isAllThatChanges;
   private static double now = 1.0;

   private GuiSize() {
   }

   public static boolean isAvailable() {
      return UraniumMixinPlugin.states().isOn("menus.gui_size");
   }

   public static double refine(int whole) {
      Minecraft game = Minecraft.getInstance();
      int option = game.options.guiScale().get();
      if (chosen != 0 && InBetween.whole(chosen) != option) {
         chosen = 0;
         save();
      }

      now = InBetween.exact(chosen, option, whole, game.isEnforceUnicode());
      return now;
   }

   public static double now() {
      return now;
   }

   public static double drawn() {
      return now;
   }

   public static void choose(int parts) {
      Minecraft game = Minecraft.getInstance();
      int percent = parts * 100 / 20;
      chosen = percent % 100 == 0 ? 0 : percent;
      int option = InBetween.whole(percent);
      if (game.options.guiScale().get() == option) {
         game.resizeDisplay();
      } else {
         game.options.guiScale().set(option);
         game.resizeDisplay();
      }
   }

   public static void save() {
      if (CHOICES.number("gui.size", 0) != chosen) {
         try {
            CHOICES.setNumber("gui.size", chosen);
         } catch (IOException e) {
            Uranium.LOGGER.error("Could not save the size of the GUI", e);
         }
      }
   }
}
