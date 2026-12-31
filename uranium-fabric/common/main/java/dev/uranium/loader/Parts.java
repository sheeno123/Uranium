package dev.uranium.loader;

import java.util.Collection;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.boss.EnderDragonPart;
import net.minecraft.world.level.Level;

/** Entities that are only a part of another one. Without Forge, the dragon is the only one that has them. */
public final class Parts {
   private Parts() {
   }

   public static Collection<EnderDragonPart> of(Level level) {
      return level instanceof ServerLevel server ? server.dragonParts.values() : List.of();
   }
}
