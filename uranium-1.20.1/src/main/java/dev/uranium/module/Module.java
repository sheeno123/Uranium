package dev.uranium.module;

import java.util.List;
import java.util.Set;

public record Module(String id, String name, String what, String parity, String onlyWith, List<String> handledBy) {
   private static final Set<String> EXTRAS = Set.of("distant", "menus", "shaders", "view");

   public Module {
      handledBy = List.copyOf(handledBy);
   }

   public String group() {
      return this.id.substring(0, this.id.indexOf(46));
   }

   public boolean isOptimization() {
      return !EXTRAS.contains(this.group());
   }
}
