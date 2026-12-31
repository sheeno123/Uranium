package dev.uranium.client;

import dev.uranium.client.distant.DistantLand;
import dev.uranium.client.look.Look;
import dev.uranium.client.menu.data.LastFrame;
import dev.uranium.client.menu.page.Backdrop;
import dev.uranium.client.menu.page.options.PlainVideoScreen;
import dev.uranium.client.sky.Fog;
import dev.uranium.client.view.Fullbright;
import dev.uranium.client.view.Zoom;
import dev.uranium.module.UraniumMixinPlugin;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import org.lwjgl.glfw.GLFW;

@EventBusSubscriber(modid = "uranium", value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class UraniumClient {
   private static final KeyMapping FULLBRIGHT = new KeyMapping("key.uranium.fullbright", GLFW.GLFW_KEY_UNKNOWN, KeyMapping.CATEGORY_MISC);

   private UraniumClient() {
   }

   @SubscribeEvent
   public static void addKeys(RegisterKeyMappingsEvent event) {
      if (UraniumMixinPlugin.states().isOn("view.zoom")) {
         event.register(Zoom.KEY);
      }

      if (Fullbright.isAvailable()) {
         event.register(FULLBRIGHT);
         NeoForge.EVENT_BUS.addListener(UraniumClient::afterTick);
      }
   }

   @SubscribeEvent
   public static void addShaders(RegisterShadersEvent event) {
      Shaders.register(event);
   }

   @SubscribeEvent
   public static void setUp(FMLClientSetupEvent event) {
      NeoForge.EVENT_BUS.addListener(Fog::clear);
      if (Look.isAvailable()) {
         // before the menus take a picture of the world
         NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, Look::draw);
         NeoForge.EVENT_BUS.addListener(Look::leaveWorld);
      }

      if (DistantLand.isAvailable()) {
         NeoForge.EVENT_BUS.addListener(DistantLand::draw);
         NeoForge.EVENT_BUS.addListener(DistantLand::moveFog);
         NeoForge.EVENT_BUS.addListener(DistantLand::leaveWorld);
         NeoForge.EVENT_BUS.addListener(DistantLand::leaveChunk);
      }

      if (UraniumMixinPlugin.states().isOn("menus.replace_vanilla_screens")) {
         NeoForge.EVENT_BUS.addListener(UraniumClient::afterWorld);
      }

      if (UraniumMixinPlugin.states().isOn("menus.settings_button")) {
         NeoForge.EVENT_BUS.addListener(UraniumClient::addSettingsButton);
      }
   }

   private static void afterWorld(RenderLevelStageEvent event) {
      if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_LEVEL) {
         LastFrame.worldIsDrawn();
         Backdrop.worldIsDrawn(event.getProjectionMatrix());
      }
   }

   /** On the options screen, since other mods replace the one with the video settings. */
   private static void addSettingsButton(ScreenEvent.Init.Post event) {
      if (event.getScreen().getClass() == OptionsScreen.class) {
         Screen options = event.getScreen();
         Minecraft game = Minecraft.getInstance();
         event.addListener(
            Button.builder(Component.translatable("uranium.settings.button"), button -> game.setScreen(new PlainVideoScreen(options, game.options)))
               .bounds(options.width / 2 - 100, options.height - 24, 200, 20)
               .build()
         );
      }
   }

   private static void afterTick(ClientTickEvent.Post event) {
      while (FULLBRIGHT.consumeClick()) {
         Fullbright.turn(!Fullbright.isOn());
      }
   }
}
