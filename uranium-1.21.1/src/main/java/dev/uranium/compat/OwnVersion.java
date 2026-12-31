package dev.uranium.compat;

/** Whether a class has its own version of a method. */
public final class OwnVersion extends ClassValue<Boolean> {
   private final Class<?> base;
   private final String method;
   private final Class<?>[] parameters;

   public OwnVersion(Class<?> base, String method, Class<?>... parameters) {
      this.base = base;
      this.method = method;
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
