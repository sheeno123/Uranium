package dev.uranium.client.menu.data;

import java.util.Arrays;

public enum WorldStep {
   FINDING_SPAWN("uranium.loading.finding_spawn"),
   BUILDING_TERRAIN("uranium.loading.building_terrain"),
   LOADING_TERRAIN("uranium.loading.loading_terrain"),
   GROWING_TREES("uranium.loading.growing_trees"),
   LIGHTING_CHUNKS("uranium.loading.lighting_chunks"),
   ALMOST_THERE("uranium.loading.almost_there");

   private final String key;

   WorldStep(String key) {
      this.key = key;
   }

   public String key() {
      return this.key;
   }

   public static WorldStep of(int[] chunks, boolean isNew) {
      int half = Arrays.stream(chunks).sum() / 2;
      int seen = 0;
      WorldStep.Chunk middle = WorldStep.Chunk.NOTHING;

      for (WorldStep.Chunk state : WorldStep.Chunk.values()) {
         seen += chunks[state.ordinal()];
         if (seen > half) {
            middle = state;
            break;
         }
      }
      return switch (middle) {
         case NOTHING -> isNew ? BUILDING_TERRAIN : LOADING_TERRAIN;
         case TERRAIN -> GROWING_TREES;
         case TREES, LIGHT -> LIGHTING_CHUNKS;
         case FINISHED -> ALMOST_THERE;
      };
   }

   public enum Chunk {
      NOTHING,
      TERRAIN,
      TREES,
      LIGHT,
      FINISHED;
   }
}
