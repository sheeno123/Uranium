package dev.uranium.client;

import dev.uranium.Uranium;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import java.lang.reflect.Method;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

/** Whether Oculus draws the world with a shader pack. */
public final class ShaderPack {
   private static @Nullable Object api;
   private static Method inUse;
   private static Method shadowPass;
   private static Object settings;
   private static Method blocks;

   static {
      try {
         Class<?> type = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
         inUse = type.getMethod("isShaderPackInUse");
         shadowPass = type.getMethod("isRenderingShadowPass");
         Class<?> world = Class.forName("net.irisshaders.iris.shaderpack.materialmap.WorldRenderingSettings");
         settings = world.getField("INSTANCE").get(null);
         blocks = world.getMethod("getBlockStateIds");
         api = type.getMethod("getInstance").invoke(null);
      } catch (ClassNotFoundException e) {
         // not installed
      } catch (ReflectiveOperationException | LinkageError e) {
         Uranium.LOGGER.warn("Oculus is not as expected, so distant land does not get the look of shader packs", e);
      }
   }

   private ShaderPack() {
   }

   public static boolean isOn() {
      return is(inUse);
   }

   public static boolean isInShadowPass() {
      return is(shadowPass);
   }

   /** The number that the pack knows a block by, or -1. */
   public static int number(Block block) {
      try {
         return blocks.invoke(settings) instanceof Object2IntMap<?> ids ? ids.getOrDefault(block.defaultBlockState(), -1) : -1;
      } catch (ReflectiveOperationException e) {
         throw new IllegalStateException(e);
      }
   }

   private static boolean is(Method method) {
      try {
         return api != null && (boolean)method.invoke(api);
      } catch (ReflectiveOperationException e) {
         throw new IllegalStateException(e);
      }
   }
}