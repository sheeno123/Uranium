package dev.uranium.client.sky;

import dev.uranium.Uranium;
import dev.uranium.module.Choices;
import dev.uranium.module.UraniumMixinPlugin;
import java.io.IOException;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.material.FogType;
import net.neoforged.neoforge.client.event.ViewportEvent;

public final class Fog {
   private static final Choices CHOICES = UraniumMixinPlugin.states().choices();
   private static boolean on = isUraniumOff() || CHOICES.get("fog", true);
   private static boolean boss = isUraniumOff() || CHOICES.get("boss_fog", true);

   private Fog() {
   }

   private static boolean isUraniumOff() {
      return "false".equals(System.getProperty("uranium.enabled"));
   }

   public static boolean isOn() {
      return on;
   }

   public static void turn(boolean on) {
      Fog.on = on;
      keep("fog", on);
   }

   public static boolean isBossOn() {
      return boss;
   }

   public static void turnBoss(boolean on) {
      boss = on;
      keep("boss_fog", on);
   }

   /** Water, lava, snow, blindness and darkness keep theirs. */
   public static void clear(ViewportEvent.RenderFog event) {
      if (!on && event.getType() == FogType.NONE && !isBlind(event.getCamera().getEntity())) {
         event.setNearPlaneDistance(1.0E9F);
         event.setFarPlaneDistance(2.0E9F);
         event.setCanceled(true);
      }
   }

   public static boolean isBlind(Entity entity) {
      return entity instanceof LivingEntity living && (living.hasEffect(MobEffects.BLINDNESS) || living.hasEffect(MobEffects.DARKNESS));
   }

   private static void keep(String name, boolean on) {
      try {
         CHOICES.set(name, on, true);
      } catch (IOException e) {
         Uranium.LOGGER.error("Could not save the choice for {}", name, e);
      }
   }
}