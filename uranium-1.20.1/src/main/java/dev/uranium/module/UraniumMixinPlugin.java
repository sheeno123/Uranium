package dev.uranium.module;

import dev.uranium.Uranium;
import dev.uranium.compat.Conflicts;
import dev.uranium.compat.OtherMods;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraftforge.fml.loading.FMLPaths;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

public final class UraniumMixinPlugin implements IMixinConfigPlugin {
   private static final String[] PACKAGES = {"dev.uranium.mixin.", "dev.uranium.client.mixin."};
   /** Always there, and does nothing until a setting asks for it. */
   private static final String CORE = "core";
   private static ModuleStates states;
   private static Conflicts conflicts;

   public static synchronized ModuleStates states() {
      if (states == null) {
         OtherMods otherMods = new OtherMods();
         conflicts = otherMods.conflicts();
         states = ModuleStates.load(FMLPaths.CONFIGDIR.get().resolve("uranium.properties"), otherMods);
         report(states);
         Runtime.getRuntime().addShutdownHook(new Thread(UraniumMixinPlugin::lookForConflicts, "Uranium conflicts"));
      }

      return states;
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

      groups.forEach((why, modules) -> Uranium.LOGGER.info("{}: {}", why, String.join(", ", modules)));
      List<Module> optimizations = states.useful().stream().filter(Module::isOptimization).toList();
      Uranium.LOGGER.info("{} of {} optimizations are on", optimizations.stream().filter(module -> states.isOn(module.id())).count(), optimizations.size());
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

   /** The package of a mixin is the id of its module. */
   private static String moduleOf(String mixin) {
      for (String start : PACKAGES) {
         if (mixin.startsWith(start)) {
            return mixin.substring(start.length(), mixin.lastIndexOf('.'));
         }
      }

      throw new IllegalArgumentException(mixin + " is not one of ours");
   }

   @Override
   public void onLoad(String mixinPackage) {
      states();
   }

   @Override
   public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
      String module = moduleOf(mixinClassName);
      return module.equals(CORE) || states().isOn(module);
   }

   @Override
   public String getRefMapperConfig() {
      return null;
   }

   @Override
   public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
   }

   @Override
   public List<String> getMixins() {
      return null;
   }

   @Override
   public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
      String module = moduleOf(mixinClassName);
      if (!module.equals(CORE)) {
         conflicts.changes(module, targetClassName);
      }
   }

   @Override
   public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
   }
}
