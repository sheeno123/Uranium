package dev.uranium.compat;

import dev.uranium.module.Surroundings;
import java.io.IOException;
import net.fabricmc.loader.api.FabricLoader;

public final class OtherMods implements Surroundings {
   private final FabricLoader mods = FabricLoader.getInstance();
   private final Conflicts conflicts = new Conflicts(
      this.mods.getConfigDir().resolve("uranium-conflicts.properties"),
      Conflicts.fingerprint(
         this.mods.getAllMods().stream().map(mod -> mod.getMetadata().getId() + " " + mod.getMetadata().getVersion().getFriendlyString()).sorted().toList()
      )
   );

   public Conflicts conflicts() {
      return this.conflicts;
   }

   @Override
   public boolean isInstalled(String mod) {
      return this.mods.isModLoaded(mod);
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
