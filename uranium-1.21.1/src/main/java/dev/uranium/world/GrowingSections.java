package dev.uranium.world;

import net.minecraft.world.level.chunk.LevelChunkSection;

public final class GrowingSections {
   private final LevelChunkSection[] sections;
   private final boolean[] growing;
   private boolean outdated;

   public GrowingSections(LevelChunkSection[] sections) {
      this.sections = sections;
      this.growing = new boolean[sections.length];
      this.lookAgain();
   }

   public void lookAgain() {
      for (int i = 0; i < this.sections.length; i++) {
         ((GrowingSections.Section)this.sections[i]).uranium$reportTo(this);
         this.growing[i] = this.sections[i].isRandomlyTicking();
      }

      this.outdated = false;
   }

   public void changed() {
      this.outdated = true;
   }

   public boolean isGrowing(int section) {
      if (this.outdated) {
         this.lookAgain();
      }

      return this.growing[section];
   }

   public interface Chunk {
      GrowingSections uranium$growingSections();
   }

   public interface Section {
      void uranium$reportTo(GrowingSections var1);
   }
}
