package dev.uranium.client;

import dev.uranium.client.distant.DistantLand;
import dev.uranium.client.look.Look;
import dev.uranium.client.menu.data.LastFrame;
import dev.uranium.client.menu.page.Backdrop;
import dev.uranium.client.menu.page.options.PlainVideoScreen;
import dev.uranium.client.sky.Fog;
import dev.uranium.client.view.Fullbright;
import dev.uranium.client.view.Zoom;
import dev.uranium.loader.ChunkEvent;
import dev.uranium.loader.LevelEvent;
import dev.uranium.loader.RenderLevelStageEvent;
import dev.uranium.loader.ViewportEvent;
import dev.uranium.module.UraniumMixinPlugin;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientChunkEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.CoreShaderRegistrationCallback;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import org.lwjgl.glfw.GLFW;

/** The same as in the versions for Forge, only that Fabric has other events. Those it does not have come from the mixins of the loader package. */
public final class UraniumClient implements ClientModInitializer {
   private static final KeyMapping FULLBRIGHT = new KeyMapping("key.uranium.fullbright", GLFW.GLFW_KEY_UNKNOWN, KeyMapping.CATEGORY_MISC);
   private static final boolean MENUS = UraniumMixinPlugin.states().isOn("menus.replace_vanilla_screens");

   @Override
   public void onInitializeClient() {
      if (UraniumMixinPlugin.states().isOn("view.zoom")) {
         KeyBindingHelper.registerKeyBinding(Zoom.KEY);
      }

      if (Fullbright.isAvailable()) {
         KeyBindingHelper.registerKeyBinding(FULLBRIGHT);
         ClientTickEvents.END_CLIENT_TICK.register(game -> {
            while (FULLBRIGHT.consumeClick()) {
               Fullbright.turn(!Fullbright.isOn());
            }
         });
      }

      CoreShaderRegistrationCallback.EVENT.register(Shaders::register);
      if (DistantLand.isAvailable()) {
         ServerWorldEvents.UNLOAD.register((server, level) -> DistantLand.leaveWorld(new LevelEvent.Unload(level)));
         ClientChunkEvents.CHUNK_UNLOAD.register((level, chunk) -> DistantLand.leaveChunk(new ChunkEvent.Unload(level, chunk)));
      }

      if (UraniumMixinPlugin.states().isOn("menus.settings_button")) {
         ScreenEvents.AFTER_INIT.register((game, screen, width, height) -> addSettingsButton(game, screen));
      }
   }

   public static void draw(RenderLevelStageEvent event) {
      if (Look.isAvailable()) {
         // before the menus take a picture of the world
         Look.draw(event);
      }

      if (DistantLand.isAvailable()) {
         DistantLand.draw(event);
      }

      if (MENUS && event.getStage() == RenderLevelStageEvent.Stage.AFTER_LEVEL) {
         LastFrame.worldIsDrawn();
         Backdrop.worldIsDrawn(event.getProjectionMatrix());
      }
   }

   public static void fog(ViewportEvent.RenderFog event) {
      Fog.clear(event);
      if (DistantLand.isAvailable()) {
         DistantLand.moveFog(event);
      }
   }

   public static void leaveWorld(Level level) {
      LevelEvent.Unload event = new LevelEvent.Unload(level);
      if (Look.isAvailable()) {
         Look.leaveWorld(event);
      }

      if (DistantLand.isAvailable()) {
         DistantLand.leaveWorld(event);
      }
   }

   /** On the options screen, since other mods replace the one with the video settings. */
   private static void addSettingsButton(Minecraft game, Screen options) {
      if (options.getClass() == OptionsScreen.class) {
         Screens.getButtons(options).add(
            Button.builder(Component.translatable("uranium.settings.button"), button -> game.setScreen(new PlainVideoScreen(options, game.options)))
               .bounds(options.width / 2 - 100, options.height - 24, 200, 20)
               .build()
         );
      }
   }
}
