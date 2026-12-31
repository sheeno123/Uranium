package dev.uranium.compat;

import dev.uranium.module.Surroundings;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.fml.loading.LoadingModList;

public final class OtherMods implements Surroundings {
   /** The Forge versions of the mods Uranium steps aside for. */
   private static final Map<String, List<String>> ON_FORGE = Map.of(
      "lithium", List.of("canary", "radium"),
      "sodium", List.of("embeddium", "rubidium"),
      "iris", List.of("oculus"),
      "scalablelux", List.of("starlight")
   );
   private final LoadingModList mods = LoadingModList.get();
   private final Conflicts conflicts = new Conflicts(
      FMLPaths.CONFIGDIR.get().resolve("uranium-conflicts.properties"),
      Conflicts.fingerprint(this.mods.getMods().stream().map(mod -> mod.getModId() + " " + mod.getVersion()).toList())
   );

   public Conflicts conflicts() {
      return this.conflicts;
   }

   @Override
   public boolean isInstalled(String mod) {
      return this.mods.getModFileById(mod) != null || ON_FORGE.getOrDefault(mod, List.of()).stream().anyMatch(other -> this.mods.getModFileById(other) != null);
   }

   @Override
   public boolean hasFailed(String module) {
      return this.conflicts.hasFailed(module);
   }

   @Override
   public void tryAgain(String module) throws IOException {
      this.conflicts.forget(module);
   }

   // shortcut: only knows mods by name, port MixinReader to SRG names when an unlisted mod clashes
   @Override
   public String overlappingMod(String module) {
      return null;
   }
}
