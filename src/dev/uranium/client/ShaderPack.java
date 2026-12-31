package dev.uranium.client;

import dev.uranium.Uranium;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import net.fabricmc.loader.api.FabricLoader;
import org.jspecify.annotations.Nullable;

/** Whether Iris draws the world with a shader pack right now. Without a pack it draws like the game itself. */
public final class ShaderPack {
   private static final @Nullable MethodHandle IN_USE = find();

   private ShaderPack() {
   }

   private static @Nullable MethodHandle find() {
      if (!FabricLoader.getInstance().isModLoaded("iris")) {
         return null;
      }

      try {
         Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
         Object iris = api.getMethod("getInstance").invoke(null);
         return MethodHandles.publicLookup().unreflect(api.getMethod("isShaderPackInUse")).bindTo(iris).asType(MethodType.methodType(boolean.class));
      } catch (ReflectiveOperationException | LinkageError e) {
         Uranium.LOGGER.warn("Could not ask Iris about its shader packs", e);
         return null;
      }
   }

   public static boolean isOn() {
      try {
         return IN_USE != null && (boolean)IN_USE.invokeExact();
      } catch (Throwable e) {
         throw new IllegalStateException("Iris did not answer", e);
      }
   }
}
