package dev.uranium.client.menu.page.options;

import dev.uranium.Uranium;
import dev.uranium.client.menu.page.MenuStyle;
import dev.uranium.client.menu.page.Words;
import dev.uranium.module.UraniumMixinPlugin;
import dev.uranium.module.Module;
import dev.uranium.module.ModuleStates;
import dev.uranium.module.Modules;
import java.io.IOException;
import java.util.List;
import net.minecraftforge.fml.ModList;
import org.jetbrains.annotations.Nullable;

final class Optimizations {
   private static final ModuleStates STATES = UraniumMixinPlugin.states();

   private Optimizations() {
   }

   static List<Module> all() {
      return STATES.useful()
         .stream()
         .filter(module -> !module.id().equals("menus.replace_vanilla_screens") || !STATES.isOnByItself("menus.replace_vanilla_screens"))
         .toList();
   }

   static String summary() {
      List<Module> all = all().stream().filter(Module::isOptimization).toList();
      return Words.ours("uranium.optimizations.on", all.stream().filter(module -> STATES.isOn(module.id())).count(), all.size());
   }

   static boolean isWanted(Module module) {
      return STATES.next(module.id()).on();
   }

   static String choose(Module module, boolean on) {
      try {
         STATES.set(module.id(), on);
         return needsRestart() ? Words.ours("uranium.optimizations.restart") : "";
      } catch (IOException e) {
         Uranium.LOGGER.error("Could not save the choice for {}", module.id(), e);
         return Words.ours("uranium.optimizations.not_saved");
      }
   }

   static boolean needsRestart() {
      return MenuStyle.needsRestart() || all().stream().anyMatch(module -> isWanted(module) != STATES.isOn(module.id()));
   }

   static String whyOff(String id) {
      ModuleStates.State now = STATES.get(id);

      return switch (now.reason()) {
         case OTHER_MOD, OVERLAP, FAILED -> (String)Modules.all()
            .stream()
            .filter(module -> module.id().equals(id))
            .map(Optimizations::describe)
            .findFirst()
            .orElseThrow();
         default -> Words.ours("uranium.disabled_in_optimizations");
      };
   }

   static String describe(Module module) {
      ModuleStates.State now = STATES.get(module.id());

      return switch (now.reason()) {
         case OTHER_MOD -> Words.ours("uranium.optimizations.other_mod", nameOf(now.otherMod()));
         case OVERLAP -> Words.ours("uranium.optimizations.overlap", nameOf(now.otherMod()));
         case FAILED -> Words.ours("uranium.optimizations.failed");
         default -> module.what();
      };
   }

   private static String nameOf(@Nullable String mod) {
      return mod == null ? "?" : ModList.get().getModContainerById(mod).map(found -> found.getModInfo().getDisplayName()).orElse(mod);
   }
}
