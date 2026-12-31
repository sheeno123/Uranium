package dev.uranium.client.menu.page.loading;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.resources.language.I18n;

public final class Destination {
   private static String name = "";

   private Destination() {
   }

   public static void set(String name) {
      Destination.name = name;
   }

   public static void set(ServerData server) {
      boolean named = !server.name.isBlank() && !server.name.equals(I18n.get("selectServer.defaultName"));
      set(!named && !Minecraft.getInstance().options.hideServerAddress ? server.ip : server.name);
   }

   public static String name() {
      return name;
   }
}
