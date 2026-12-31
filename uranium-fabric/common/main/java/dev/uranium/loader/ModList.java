package dev.uranium.loader;

import dev.uranium.Uranium;
import java.util.Optional;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screens.Screen;

public final class ModList {
   private static final ModList ALL = new ModList();

   private ModList() {
   }

   public static ModList get() {
      return ALL;
   }

   public boolean isLoaded(String mod) {
      return FabricLoader.getInstance().isModLoaded(mod);
   }

   public Optional<Container> getModContainerById(String mod) {
      return FabricLoader.getInstance().getModContainer(mod).map(found -> new Container(new Info(found.getMetadata().getName())));
   }

   /** Fabric has no list of the installed mods itself, that is what the mod "Mod Menu" is for. */
   public static boolean hasScreen() {
      return ALL.isLoaded("modmenu");
   }

   public static Screen screen(Screen parent) {
      try {
         return (Screen)Class.forName("com.terraformersmc.modmenu.api.ModMenuApi").getMethod("createModsScreen", Screen.class).invoke(null, parent);
      } catch (ReflectiveOperationException | LinkageError e) {
         Uranium.LOGGER.warn("Mod Menu does not open", e);
         return parent;
      }
   }

   public record Container(Info getModInfo) {
   }

   public record Info(String getDisplayName) {
   }
}
