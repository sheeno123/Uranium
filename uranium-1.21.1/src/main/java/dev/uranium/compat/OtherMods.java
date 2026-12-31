package dev.uranium.compat;

import dev.uranium.module.Surroundings;
import java.io.IOException;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.fml.loading.LoadingModList;

public final class OtherMods implements Surroundings {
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
      return this.mods.getModFileById(mod) != null;
   }

   @Override
   public boolean hasFailed(String module) {
      return this.conflicts.hasFailed(module);
   }

   @Override
   public void tryAgain(String module) throws IOException {
      this.conflicts.forget(module);
   }

   // shortcut: only knows mods by name, port MixinReader when an unlisted mod clashes
   @Override
   public String overlappingMod(String module) {
      return null;
   }
}
