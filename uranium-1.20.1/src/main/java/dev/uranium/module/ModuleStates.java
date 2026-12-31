package dev.uranium.module;

import java.io.IOException;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ModuleStates {
   private final Map<String, ModuleStates.State> states = new LinkedHashMap<>();
   private final Choices choices;
   private final MenuChoice menus;
   private final Surroundings surroundings;
   private final boolean enabled;

   private ModuleStates(Choices choices, MenuChoice menus, Surroundings surroundings, boolean enabled) {
      this.choices = choices;
      this.menus = menus;
      this.surroundings = surroundings;
      this.enabled = enabled;
   }

   public static ModuleStates load(Path file, Surroundings surroundings) {
      return load(file, surroundings, !"false".equals(System.getProperty("uranium.enabled")));
   }

   static ModuleStates load(Path file, Surroundings surroundings, boolean enabled) {
      Choices choices = Choices.read(file);
      ModuleStates result = new ModuleStates(choices, MenuChoice.read(file, choices), surroundings, enabled);

      for (Module module : Modules.all()) {
         result.states.put(module.id(), result.decide(module));
      }

      return result;
   }

   private ModuleStates.State decide(Module module) {
      if (!this.enabled) {
         return new ModuleStates.State(false, ModuleStates.Reason.MASTER_SWITCH, null);
      }

      if (module.onlyWith() != null && !this.surroundings.isInstalled(module.onlyWith())) {
         return new ModuleStates.State(false, ModuleStates.Reason.NOTHING_TO_DO, module.onlyWith());
      }

      Boolean choice = this.choices.get(module.id());
      if (module.id().equals("menus.replace_vanilla_screens") && choice != null && !choice && this.menus.playerWantsUranium()) {
         choice = null;
      }

      if (choice != null && choice && this.surroundings.hasFailed(module.id())) {
         return new ModuleStates.State(false, ModuleStates.Reason.FAILED, null);
      } else {
         return choice == null ? this.automatic(module) : new ModuleStates.State(choice, ModuleStates.Reason.PLAYER, null);
      }
   }

   private ModuleStates.State automatic(Module module) {
      if (Modules.isUnmeasured(module.id())) {
         return new ModuleStates.State(false, ModuleStates.Reason.DEFAULT, null);
      }

      for (String mod : module.handledBy()) {
         if (this.surroundings.isInstalled(mod)) {
            return new ModuleStates.State(false, ModuleStates.Reason.OTHER_MOD, mod);
         }
      }

      String overlapping = this.surroundings.overlappingMod(module.id());
      if (overlapping != null) {
         return new ModuleStates.State(false, ModuleStates.Reason.OVERLAP, overlapping);
      } else {
         return this.surroundings.hasFailed(module.id())
            ? new ModuleStates.State(false, ModuleStates.Reason.FAILED, null)
            : new ModuleStates.State(true, ModuleStates.Reason.DEFAULT, null);
      }
   }

   private static Module module(String id) {
      return Modules.all().stream().filter(module -> module.id().equals(id)).findFirst().orElseThrow();
   }

   public ModuleStates.State next(String id) {
      return this.decide(module(id));
   }

   public void set(String id, boolean on) throws IOException {
      if (on && this.surroundings.hasFailed(id)) {
         this.surroundings.tryAgain(id);
      }

      this.choices.set(id, on, this.automatic(module(id)).on());
   }

   public boolean isOnByItself(String id) {
      return this.enabled && this.automatic(module(id)).on();
   }

   public MenuChoice menus() {
      return this.menus;
   }

   public Choices choices() {
      return this.choices;
   }

   public List<Module> useful() {
      return Modules.all().stream().filter(module -> this.get(module.id()).reason() != ModuleStates.Reason.NOTHING_TO_DO).toList();
   }

   public ModuleStates.State get(String id) {
      ModuleStates.State state = this.states.get(id);
      if (state == null) {
         throw new IllegalArgumentException("Unknown module " + id);
      } else {
         return state;
      }
   }

   public boolean isOn(String id) {
      return this.get(id).on();
   }

   public enum Reason {
      DEFAULT,
      PLAYER,
      OTHER_MOD,
      OVERLAP,
      FAILED,
      NOTHING_TO_DO,
      MASTER_SWITCH;
   }

   public record State(boolean on, ModuleStates.Reason reason, String otherMod) {
   }
}
