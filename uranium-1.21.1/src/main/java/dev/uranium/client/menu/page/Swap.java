package dev.uranium.client.menu.page;

import dev.uranium.client.menu.data.LastFrame;
import dev.uranium.client.menu.page.dialogs.DialogPage;
import dev.uranium.client.menu.page.dialogs.MessagePage;
import dev.uranium.client.menu.page.loading.LoadingScreen;
import dev.uranium.client.menu.page.options.AccessibilityPage;
import dev.uranium.client.menu.page.options.ChatPage;
import dev.uranium.client.menu.page.options.ControlsPage;
import dev.uranium.client.menu.page.options.KeysPage;
import dev.uranium.client.menu.page.options.LanguagePage;
import dev.uranium.client.menu.page.options.OptionsPage;
import dev.uranium.client.menu.page.options.PacksPage;
import dev.uranium.client.menu.page.options.PlainVideoScreen;
import dev.uranium.client.menu.page.options.SoundPage;
import dev.uranium.client.menu.page.options.VideoPage;
import dev.uranium.client.menu.page.pause.PausePage;
import dev.uranium.client.menu.page.servers.ServersPage;
import dev.uranium.client.menu.page.skin.SkinPage;
import dev.uranium.client.menu.page.worlds.CreatePage;
import dev.uranium.client.menu.page.worlds.EditPage;
import dev.uranium.client.menu.page.worlds.WorldsPage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.ProgressScreen;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.options.AccessibilityOptionsScreen;
import net.minecraft.client.gui.screens.options.ChatOptionsScreen;
import net.minecraft.client.gui.screens.options.LanguageSelectScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.client.gui.screens.options.SkinCustomizationScreen;
import net.minecraft.client.gui.screens.options.SoundOptionsScreen;
import net.minecraft.client.gui.screens.options.VideoSettingsScreen;
import net.minecraft.client.gui.screens.options.controls.ControlsScreen;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
import net.minecraft.client.gui.screens.packs.PackSelectionScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.EditWorldScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import javax.annotation.Nullable;

public final class Swap {
   private Swap() {
   }

   public static @Nullable Screen instead(@Nullable Screen wanted) {
      Screen screen = find(wanted);
      Backdrop.screenChanges(screen);
      return screen;
   }

   private static @Nullable Screen find(@Nullable Screen wanted) {
      Menus.screenChanges();
      if (!MenuStyle.isUranium()) {
         return fitting(wanted);
      }

      if (wanted instanceof PauseScreen) {
         LastFrame.pausing();
      } else if (wanted == null) {
         LastFrame.playing();
      }

      if (Fallback.isActive()) {
         Page page = Page.in(wanted);
         return page == null ? wanted : page.vanilla();
      }

      if (wanted == null) {
         return Minecraft.getInstance().level == null ? find(new TitleScreen()) : null;
      }

      Replaceable original = (Replaceable)wanted;
      if (Page.in(wanted) == null && !original.uranium$isWanted()) {
         Screen page = original.uranium$page();
         if (page == null) {
            try {
               page = pageFor(wanted);
            } catch (RuntimeException | LinkageError e) {
               Fallback.start(wanted.getClass().getName(), e);
            }

            if (page != null) {
               original.uranium$setPage(page);
            }
         }

         return page == null ? wanted : page;
      } else {
         return wanted;
      }
   }

   public static Screen settings(@Nullable Screen parent) {
      return MenuStyle.isUranium() && !Fallback.isActive() ? new VideoPage(parent) : new PlainVideoScreen(parent, Minecraft.getInstance().options);
   }

   public static @Nullable Screen fitting(@Nullable Screen screen) {
      Page page = MenuStyle.isUranium() ? null : Page.in(screen);
      return page == null ? screen : page.vanilla();
   }

   public static void changeStyle(boolean uranium, @Nullable Screen parent) {
      MenuStyle.choose(uranium);
      Minecraft game = Minecraft.getInstance();
      Screen before = parent;

      while (before instanceof VideoPage || before instanceof VideoSettingsScreen) {
         before = before instanceof VideoPage page ? page.parent : ((VideoSettingsScreen)before).lastScreen;
      }

      game.setScreen(MenuStyle.isUranium() ? new VideoPage(before) : new VideoSettingsScreen(before, game, game.options));
   }

   public static Screen original(Screen screen) {
      if (screen instanceof Replaceable replaceable) {
         replaceable.uranium$want();
      }

      return screen;
   }

   private static @Nullable Screen pageFor(Screen screen) {
      Class<?> type = screen.getClass();
      if (type == TitleScreen.class) {
         return Minecraft.getInstance().isDemo() ? null : new MainPage();
      } else if (type == PauseScreen.class) {
         return ((PauseScreen)screen).showPauseMenu ? new PausePage() : null;
      } else if (type == OptionsScreen.class) {
         return new OptionsPage(((OptionsScreen)screen).lastScreen);
      } else if (type == PackSelectionScreen.class) {
         return packs((PackSelectionScreen)screen);
      } else if (screen instanceof OptionsSubScreen options) {
         return options(options, options.lastScreen);
      } else if (type == SelectWorldScreen.class) {
         return new WorldsPage((SelectWorldScreen)screen);
      } else if (type == JoinMultiplayerScreen.class) {
         return new ServersPage((JoinMultiplayerScreen)screen);
      } else if (type == CreateWorldScreen.class) {
         return new CreatePage((CreateWorldScreen)screen);
      } else if (type == EditWorldScreen.class) {
         return new EditPage((EditWorldScreen)screen, new SelectWorldScreen(new TitleScreen()));
      } else if (type == LevelLoadingScreen.class) {
         Backdrop.prepare();
         return LoadingScreen.instead(screen, Minecraft.getInstance().screen);
      } else if (type == ConnectScreen.class || type == ProgressScreen.class || type == ReceivingLevelScreen.class) {
         return LoadingScreen.instead(screen, Minecraft.getInstance().screen);
      } else {
         return MessagePage.isMessage(screen)
            ? MessagePage.instead(screen)
            : (DialogPage.isDialog(screen) ? DialogPage.instead(screen) : null);
      }
   }

   private static @Nullable Page options(OptionsSubScreen screen, Screen parent) {
      Class<?> type = screen.getClass();
      if (type == VideoSettingsScreen.class) {
         return new VideoPage(parent);
      } else if (type == SoundOptionsScreen.class) {
         return new SoundPage(parent);
      } else if (type == ControlsScreen.class) {
         return new ControlsPage(parent);
      } else if (type == KeyBindsScreen.class) {
         return new KeysPage(parent);
      } else if (type == ChatOptionsScreen.class) {
         return new ChatPage(parent);
      } else if (type == LanguageSelectScreen.class) {
         return new LanguagePage(parent);
      } else if (type == AccessibilityOptionsScreen.class) {
         return new AccessibilityPage(parent);
      } else {
         return type == SkinCustomizationScreen.class ? new SkinPage(parent) : null;
      }
   }

   private static @Nullable Page packs(PackSelectionScreen screen) {
      Minecraft game = Minecraft.getInstance();
      return screen.packDir.equals(game.getResourcePackDirectory()) ? new PacksPage(screen, game.screen) : null;
   }
}
