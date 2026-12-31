package dev.uranium.compat;

import cpw.mods.modlauncher.api.INameMappingService;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

/** Whether a class has its own version of a method. Takes the SRG name, which is what the method is called outside of development. */
public final class OwnVersion extends ClassValue<Boolean> {
   private final Class<?> base;
   private final String method;
   private final Class<?>[] parameters;

   public OwnVersion(Class<?> base, String srgName, Class<?>... parameters) {
      this.base = base;
      this.method = ObfuscationReflectionHelper.remapName(INameMappingService.Domain.METHOD, srgName);
      this.parameters = parameters;
   }

   @Override
   protected Boolean computeValue(Class<?> kind) {
      try {
         return kind.getMethod(this.method, this.parameters).getDeclaringClass() != this.base;
      } catch (NoSuchMethodException | LinkageError | RuntimeException e) {
         return true;
      }
   }
}
