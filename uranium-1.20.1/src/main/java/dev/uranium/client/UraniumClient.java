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
import net.minecraft.client.gui.screens.OptionsScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = "uranium", value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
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
         MinecraftForge.EVENT_BUS.addListener(UraniumClient::afterTick);
      }
   }

   @SubscribeEvent
   public static void addShaders(RegisterShadersEvent event) {
      Shaders.register(event);
   }

   @SubscribeEvent
   public static void setUp(FMLClientSetupEvent event) {
      MinecraftForge.EVENT_BUS.addListener(Fog::clear);
      if (Look.isAvailable()) {
         // before the menus take a picture of the world
         MinecraftForge.EVENT_BUS.addListener(EventPriority.HIGH, Look::draw);
         MinecraftForge.EVENT_BUS.addListener(Look::leaveWorld);
      }

      if (DistantLand.isAvailable()) {
         MinecraftForge.EVENT_BUS.addListener(DistantLand::draw);
         MinecraftForge.EVENT_BUS.addListener(DistantLand::moveFog);
         MinecraftForge.EVENT_BUS.addListener(DistantLand::leaveWorld);
         MinecraftForge.EVENT_BUS.addListener(DistantLand::leaveChunk);
      }

      if (UraniumMixinPlugin.states().isOn("menus.replace_vanilla_screens")) {
         MinecraftForge.EVENT_BUS.addListener(UraniumClient::afterWorld);
      }

      if (UraniumMixinPlugin.states().isOn("menus.settings_button")) {
         MinecraftForge.EVENT_BUS.addListener(UraniumClient::addSettingsButton);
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

   private static void afterTick(TickEvent.ClientTickEvent event) {
      while (event.phase == TickEvent.Phase.END && FULLBRIGHT.consumeClick()) {
         Fullbright.turn(!Fullbright.isOn());
      }
   }
}
