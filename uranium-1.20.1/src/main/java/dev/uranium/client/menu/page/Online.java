package dev.uranium.client.menu.page;

import com.mojang.authlib.minecraft.BanDetails;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;

public final class Online {
   private Online() {
   }

   public static String whyNot() {
      Minecraft game = Minecraft.getInstance();
      if (game.allowsMultiplayer()) {
         return "";
      }

      BanDetails ban = game.multiplayerBan();
      return I18n.get(
         ban == null
            ? "title.multiplayer.disabled"
            : (ban.expires() != null ? "title.multiplayer.disabled.banned.temporary" : "title.multiplayer.disabled.banned.permanent")
      );
   }
}
