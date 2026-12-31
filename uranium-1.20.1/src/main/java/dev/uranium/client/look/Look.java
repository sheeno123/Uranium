package dev.uranium.client.look;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.uranium.Uranium;
import dev.uranium.client.ScreenPass;
import dev.uranium.client.Shaders;
import dev.uranium.client.distant.DistantLand;
import dev.uranium.module.Choices;
import dev.uranium.module.UraniumMixinPlugin;
import java.io.IOException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.level.LevelEvent;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

/**
 * Sunlight, soft shadows and water that mirrors the sky, painted over the finished picture of the world. VulkanMod has its own
 * shaders for blocks that nobody else can change, and this way both look the same.
 */
public final class Look {
   private static final String NAME = "shaders";
   private static final Choices CHOICES = UraniumMixinPlugin.states().choices();
   /** From here on distant land has no depth in the picture and gets its light while it is drawn. */
   private static final float FAR = 384.0F;
   private static final float FURTHEST = 500.0F;
   private static boolean on = CHOICES.get(NAME, false);
   private static boolean broken;
   private static @Nullable NearBlocks blocks;
   private static @Nullable RenderTarget color;
   private static @Nullable RenderTarget shadow;

   private Look() {
   }

   public static boolean isAvailable() {
      return UraniumMixinPlugin.states().isOn("shaders.look");
   }

   public static boolean isOn() {
      return on && isAvailable();
   }

   public static void turn(boolean on) {
      Look.on = on;
      broken = false;
      if (!on) {
         close();
      }

      try {
         CHOICES.set(NAME, on, false);
      } catch (IOException e) {
         Uranium.LOGGER.error("Could not save the choice for the shaders", e);
      }
   }

   public static void change(BlockPos pos) {
      if (blocks != null) {
         blocks.change(pos);
      }
   }

   public static void leaveWorld(LevelEvent.Unload event) {
      if (blocks != null && event.getLevel() == blocks.level) {
         close();
      }
   }

   private static void close() {
      if (blocks != null) {
         blocks.close();
         blocks = null;
      }

      for (RenderTarget target : new RenderTarget[]{color, shadow}) {
         if (target != null) {
            target.destroyBuffers();
         }
      }

      color = shadow = null;
   }

   private static boolean isShown(RenderLevelStageEvent event) {
      ClientLevel level = Minecraft.getInstance().level;
      return isOn() && !broken && level != null && level.dimensionType().hasSkyLight() && event.getCamera().getFluidInCamera() == FogType.NONE;
   }

   /** Sun or moon, whichever is up. Tells the shader nothing when the look is off, and then it changes nothing. */
   public static void light(ShaderInstance shader, RenderLevelStageEvent event) {
      if (!isShown(event)) {
         shader.safeGetUniform("Fade").set(1.0E9F, 2.0E9F);
         return;
      }

      Minecraft game = Minecraft.getInstance();
      ClientLevel level = game.level;
      float partialTick = event.getPartialTick();
      double angle = level.getTimeOfDay(partialTick) * Math.PI * 2.0;
      float x = (float)-Math.sin(angle);
      float y = (float)Math.cos(angle);
      boolean day = y > -0.05F;
      // both are low in the evening, and then there is no direct light for a moment while the shadows change sides
      float strength = Mth.clamp(day ? (y + 0.05F) / 0.25F : (-y - 0.05F) / 0.25F, 0.0F, 1.0F) * (1.0F - 0.85F * level.getRainLevel(partialTick));
      float high = Mth.clamp(y / 0.4F, 0.0F, 1.0F);
      shader.safeGetUniform("ToLight").set(day ? x : -x, Math.max(0.02F, Math.abs(y)), 0.0F);
      if (day) {
         shader.safeGetUniform("Direct").set(1.2F * strength, Mth.lerp(high, 0.62F, 1.1F) * strength, Mth.lerp(high, 0.28F, 0.92F) * strength);
         shader.safeGetUniform("Ambient").set(Mth.lerp(strength, 0.9F, 0.42F), Mth.lerp(strength, 0.92F, 0.48F), Mth.lerp(strength, 0.98F, 0.62F));
      } else {
         float moon = strength * level.getMoonBrightness();
         shader.safeGetUniform("Direct").set(0.35F * moon, 0.42F * moon, 0.6F * moon);
         shader.safeGetUniform("Ambient").set(0.85F, 0.9F, 1.0F);
      }

      Vec3 zenith = level.getSkyColor(event.getCamera().getPosition(), partialTick);
      shader.safeGetUniform("Zenith").set((float)zenith.x, (float)zenith.y, (float)zenith.z);
      float[] horizon = RenderSystem.getShaderFogColor();
      shader.safeGetUniform("Horizon").set(horizon[0], horizon[1], horizon[2]);
      if (DistantLand.isShown()) {
         shader.safeGetUniform("Fade").set(FAR, FURTHEST);
      } else {
         // what is in the fog has to stay the color of the sky
         float end = game.options.getEffectiveRenderDistance() * 16.0F;
         shader.safeGetUniform("Fade").set(end - Mth.clamp(end / 5.0F, 8.0F, 64.0F), end);
      }
   }

   public static void draw(RenderLevelStageEvent event) {
      if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL || !isShown(event)) {
         return;
      }

      ShaderInstance shadows = Shaders.get("look_shadow");
      ShaderInstance lights = Shaders.get("look_light");
      if (shadows != null && lights != null) {
         try {
            draw(event, shadows, lights);
         } catch (RuntimeException | LinkageError e) {
            broken = true;
            Uranium.LOGGER.error("The shaders do not work here, so they are off until you switch them on again", e);
            close();
         }
      }
   }

   private static void draw(RenderLevelStageEvent event, ShaderInstance shadows, ShaderInstance lights) {
      Minecraft game = Minecraft.getInstance();
      Vec3 camera = event.getCamera().getPosition();
      if (blocks == null || blocks.level != game.level) {
         close();
         blocks = new NearBlocks(game.level);
      }

      blocks.update(SectionPos.blockToSectionCoord(camera.x), SectionPos.blockToSectionCoord(camera.y), SectionPos.blockToSectionCoord(camera.z));
      RenderTarget main = game.getMainRenderTarget();
      color = fit(color, main);
      shadow = fit(shadow, main);
      // at this stage the pose stack of the event holds the projection once more and not the view
      Matrix4f fromScreen = new Matrix4f().set(RenderSystem.getInverseViewRotationMatrix()).mul(new Matrix4f(event.getProjectionMatrix()).assume(0).invert());
      float seconds = (game.level.getGameTime() % 72000L + event.getPartialTick()) / 20.0F;

      for (ShaderInstance shader : new ShaderInstance[]{shadows, lights}) {
         light(shader, event);
         shader.safeGetUniform("Flip").set(ScreenPass.VULKAN ? 1.0F : 0.0F);
         shader.safeGetUniform("FromScreen").set(fromScreen);
         shader.safeGetUniform("Camera")
            .set((float)Mth.positiveModulo(camera.x, 256.0), (float)Mth.positiveModulo(camera.y, 128.0), (float)Mth.positiveModulo(camera.z, 256.0));
         shader.safeGetUniform("Clouds").set((float)(game.level.effects().getCloudHeight() - camera.y));
         shader.safeGetUniform("Sea").set((float)(game.level.getSeaLevel() - 1.0 / 9.0 - camera.y));
         shader.safeGetUniform("Seconds").set(seconds);
      }

      DepthOf depth = new DepthOf(main);
      main.bindRead();
      depth.bindRead();
      ScreenPass.draw(shadow, shadows, depth.getColorTextureId(), blocks.blockTexture(), blocks.lightTexture());
      shadow.unbindWrite();
      main.bindRead();
      depth.bindRead();
      shadow.bindRead();
      ScreenPass.draw(color, lights, main.getColorTextureId(), depth.getColorTextureId(), shadow.getColorTextureId());
      color.unbindWrite();
      main.bindRead();
      ScreenPass.copyColor(color, main);
      main.bindWrite(true);
   }

   /**
    * VulkanMod makes a picture readable when a target with it as its color is bound for that, but only while nothing is being drawn.
    * It has a way to copy depth, too, but that copies what was there before this frame.
    */
   private static final class DepthOf extends RenderTarget {
      DepthOf(RenderTarget target) {
         super(false);
         this.colorTextureId = target.getDepthTextureId();
      }
   }

   private static RenderTarget fit(@Nullable RenderTarget target, RenderTarget main) {
      if (target == null) {
         return new TextureTarget(main.width, main.height, false, Minecraft.ON_OSX);
      }

      if (target.width != main.width || target.height != main.height) {
         target.resize(main.width, main.height, Minecraft.ON_OSX);
      }

      return target;
   }
}