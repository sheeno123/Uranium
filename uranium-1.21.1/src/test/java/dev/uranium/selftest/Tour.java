package dev.uranium.selftest;

import dev.uranium.client.menu.page.Fallback;
import dev.uranium.client.menu.page.MenuStyle;
import dev.uranium.client.menu.page.Page;
import dev.uranium.client.menu.page.options.PlainVideoScreen;
import java.lang.reflect.Constructor;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.packs.PackSelectionScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/** Opens one page after the other and takes a picture of each. */
final class Tour {
   private static final int STAY = 16;
   private final List<Stop> stops = new ArrayList<>();
   private int time;

   static Tour outside() {
      Minecraft game = Minecraft.getInstance();
      Tour tour = new Tour();
      tour.add("main", TitleScreen::new);
      tour.add("options", () -> new OptionsScreen(new TitleScreen(), game.options));
      for (String name : List.of("VideoPage", "QualityPage", "PerformancePage", "OptimizationsPage", "SoundPage", "ControlsPage", "KeysPage", "LanguagePage", "ChatPage", "InterfacePage", "AccessibilityPage", "MorePage")) {
         tour.add(name, () -> page("options." + name));
      }

      for (String name : List.of("SkinPage", "SkinsPage", "CapesPage")) {
         tour.add(name, () -> page("skin." + name));
      }

      tour.add("packs", () -> new PackSelectionScreen(game.getResourcePackRepository(), done -> {
      }, game.getResourcePackDirectory(), Component.translatable("resourcePack.title")));
      tour.add("servers", () -> new JoinMultiplayerScreen(new TitleScreen()));
      tour.add("plain", () -> new PlainVideoScreen(new TitleScreen(), game.options));
      tour.stops.add(new Stop("create", () -> CreateWorldScreen.openFresh(game, new TitleScreen())));
      return tour;
   }

   static Tour inside() {
      Tour tour = new Tour();
      tour.add("pause", () -> new PauseScreen(true));
      for (String name : List.of("WorldPage", "LanPage")) {
         tour.stops.add(new Stop(name, () -> {
            Screen pause = Page.in(Minecraft.getInstance().screen);
            if (pause != null) {
               press(name.equals("WorldPage") ? "world" : "uranium.pause.lan");
            }
         }));
      }

      return tour;
   }

   static Tour worlds() {
      Tour tour = new Tour();
      tour.add("left", TitleScreen::new);
      tour.add("worlds", () -> new SelectWorldScreen(new TitleScreen()));
      tour.stops.add(new Stop("edit", () -> press("uranium.worlds.edit")));
      return tour;
   }

   private void add(String name, Supplier<Screen> screen) {
      this.stops.add(new Stop(name, () -> Minecraft.getInstance().setScreen(screen.get())));
   }

   /** Finds the button with the keyboard, like a player without a mouse. */
   private static void press(String id) {
      Page page = Page.in(Minecraft.getInstance().screen);
      if (page != null) {
         page.menu().focusQuietly(id);
         // through the game's own class, since only its names are known to the build of these tests
         ((Screen)page).keyPressed(GLFW.GLFW_KEY_ENTER, 0, 0);
      }
   }

   private static Screen page(String name) {
      try {
         Constructor<?> constructor = Class.forName("dev.uranium.client.menu.page." + name).getDeclaredConstructor(Screen.class);
         constructor.setAccessible(true);
         return (Screen)constructor.newInstance(new TitleScreen());
      } catch (ReflectiveOperationException e) {
         throw new IllegalStateException(e);
      }
   }

   boolean goOn() {
      int now = this.time++;
      Stop stop = this.stops.get(Math.min(now / STAY, this.stops.size() - 1));
      if (now % STAY == 0 && now / STAY < this.stops.size()) {
         SelfTest.guard("open " + stop.name, stop.open::run);
      } else if (now % STAY == STAY - 5) {
         SelfTest.picture = "menu-" + String.format("%02d", now / STAY) + "-" + stop.name + ".png";
         Screen screen = Minecraft.getInstance().screen;
         boolean ours = Page.in(screen) != null;
         SelfTest.expect("page " + stop.name, screen != null && (ours == MenuStyle.isUranium() || stop.name.equals("plain")) && !Fallback.isActive(), String.valueOf(screen == null ? null : screen.getClass().getSimpleName()));
      }

      return now < this.stops.size() * STAY;
   }

   private record Stop(String name, Runnable open) {
   }
}