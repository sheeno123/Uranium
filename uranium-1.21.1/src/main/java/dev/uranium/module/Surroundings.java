package dev.uranium.module;

import java.io.IOException;

public interface Surroundings {
   boolean isInstalled(String var1);

   String overlappingMod(String var1);

   boolean hasFailed(String var1);

   default void tryAgain(String module) throws IOException {
   }
}
