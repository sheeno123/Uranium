package dev.uranium.client.menu.data;

import org.jetbrains.annotations.Nullable;

public enum ServerStep {
   FINDING("uranium.loading.finding_server", "connect.connecting"),
   SHAKING_HANDS("uranium.loading.shaking_hands", "connect.negotiating"),
   LOGGING_IN("uranium.loading.logging_in", "connect.authorizing"),
   LOADING_TERRAIN("uranium.loading.loading_terrain", "multiplayer.downloadingTerrain"),
   ALMOST_THERE("uranium.loading.almost_there", "connect.joining");

   private final String key;
   private final String gameKey;

   ServerStep(String key, String gameKey) {
      this.key = key;
      this.gameKey = gameKey;
   }

   public String key() {
      return this.key;
   }

   public String gameKey() {
      return this.gameKey;
   }

   public double fraction() {
      return (this.ordinal() + 0.5) / values().length;
   }

   public static @Nullable ServerStep of(String status, boolean connected) {
      return switch (status) {
         case "connect.connecting", "connect.transferring" -> connected ? SHAKING_HANDS : FINDING;
         case "connect.negotiating" -> SHAKING_HANDS;
         case "connect.authorizing", "connect.encrypting", "connect.joining" -> LOGGING_IN;
         default -> null;
      };
   }
}
