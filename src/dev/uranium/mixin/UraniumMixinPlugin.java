package dev.uranium.mixin;

import dev.uranium.Uranium;
import dev.uranium.compat.Conflicts;
import dev.uranium.compat.OtherMods;
import dev.uranium.compat.Overlaps;
import dev.uranium.module.Module;
import dev.uranium.module.ModuleStates;
import dev.uranium.module.Modules;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

public final class UraniumMixinPlugin implements IMixinConfigPlugin {
   private static final Set<String> LOADED = new HashSet<>();
   private static boolean looked;
   private static ModuleStates states;
   private static Conflicts conflicts;

   public static synchronized ModuleStates states() {
      if (states == null) {
         FabricLoader loader = FabricLoader.getInstance();
         OtherMods otherMods = new OtherMods(loader);
         conflicts = otherMods.conflicts();
         states = ModuleStates.load(loader.getConfigDir().resolve("uranium.properties"), otherMods);
         report(states);
         if (otherMods.isInstalled("iris")) {
            Uranium.LOGGER.warn("Distant land is hidden while a shader pack of Iris is on.");
         }

         Runtime.getRuntime().addShutdownHook(new Thread(UraniumMixinPlugin::lookForConflicts, "Uranium conflicts"));
      }

      return states;
   }

   /** The timers for each pass. Also with -Duranium.enabled=false, to measure the game without Uranium's parts. */
   public static boolean timers() {
      return states().choices().get("uranium.timers", false);
   }

   private static void report(ModuleStates states) {
      Map<String, List<String>> groups = new LinkedHashMap<>();

      for (Module module : Modules.all()) {
         ModuleStates.State state = states.get(module.id());

         String why = switch (state.reason()) {
            case OTHER_MOD -> "Off because " + state.otherMod() + " already does it";
            case OVERLAP -> "Off because " + state.otherMod() + " changes the same part of the game";
            case FAILED -> "Off because it did not work with these mods before, see uranium-conflicts.properties";
            case PLAYER -> "Switched " + (state.on() ? "on" : "off") + " in uranium.properties";
            default -> null;
         };
         if (why != null) {
            groups.computeIfAbsent(why, key -> new ArrayList<>()).add(module.id());
         }
      }

      groups.forEach((whyx, modules) -> Uranium.LOGGER.info("{}: {}", whyx, String.join(", ", modules)));
      List<Module> optimizations = states.useful().stream().filter(Module::isOptimization).toList();
      Uranium.LOGGER.info("{} of {} optimizations are on", optimizations.stream().filter(modulex -> states.isOn(modulex.id())).count(), optimizations.size());
   }

   private static void lookForConflicts() {
      Thread search = new Thread(() -> {
         try {
            conflicts.writeDown(UraniumMixinPlugin.class.getClassLoader());
         } catch (IOException e) {
            Uranium.LOGGER.warn("Could not write down which optimizations don't work with the installed mods", e);
         }
      }, "Uranium conflict search");
      search.setDaemon(true);
      search.start();

      try {
         search.join(3000L);
      } catch (InterruptedException e) {
         Thread.currentThread().interrupt();
      }
   }

   public void onLoad(String mixinPackage) {
      states();
      LOADED.add(mixinPackage);
   }

   /** Fabric leaves out a whole list with one quiet line if anything goes wrong while it is loaded. All lists are loaded before this is asked. */
   private static void lookForMissingLists() {
      List<String> lists = FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT
         ? List.of("dev.uranium.mixin", "dev.uranium.client.mixin")
         : List.of("dev.uranium.mixin");

      for (String list : lists) {
         if (!LOADED.contains(list)) {
            Uranium.LOGGER.error("Half of Uranium is missing: the changes in {} were not loaded, please report this", list);
         }
      }

      for (Module module : Modules.all()) {
         if (!module.id().matches("[a-z]+\\.[a-z_]+")) {
            Uranium.LOGGER.error("Half of Uranium may be missing: a part has the wrong name \"{}\", please report this", module.id());
         }
      }
   }

   public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
      if (mixinClassName.startsWith("dev.uranium.client.mixin.timers.")) {
         return timers();
      }

      if (mixinClassName.startsWith("dev.uranium.client.mixin.turns.")) {
         return !Modules.TURNS.isEmpty();
      }

      String module = Overlaps.moduleOf(mixinClassName);
      return module == null ? !"false".equals(System.getProperty("uranium.enabled")) : states().isOn(module);
   }

   public String getRefMapperConfig() {
      return null;
   }

   public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
   }

   public List<String> getMixins() {
      if (!looked) {
         looked = true;
         lookForMissingLists();
      }

      return null;
   }

   public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
      String module = Overlaps.moduleOf(mixinClassName);
      if (module != null) {
         conflicts.changes(module, targetClassName);
      }
   }

   public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
   }
}
