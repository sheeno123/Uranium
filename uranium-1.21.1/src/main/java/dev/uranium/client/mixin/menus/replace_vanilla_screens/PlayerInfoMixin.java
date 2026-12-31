package dev.uranium.client.mixin.menus.replace_vanilla_screens;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.authlib.GameProfile;
import dev.uranium.client.menu.page.MenuStyle;
import dev.uranium.client.menu.page.skin.Wardrobe;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.PlayerSkin;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(PlayerInfo.class)
abstract class PlayerInfoMixin {
   @Shadow
   @Final
   private GameProfile profile;

   @ModifyReturnValue(method = "getSkin", at = @At("RETURN"))
   private PlayerSkin uranium$dress(PlayerSkin worn) {
      return MenuStyle.isUranium() && Wardrobe.dresses(this.profile)
         ? new PlayerSkin(Wardrobe.skin(worn.texture()), worn.textureUrl(), Wardrobe.cape(worn.capeTexture()), Wardrobe.wings(worn.elytraTexture()), Wardrobe.model(worn.model()), worn.secure())
         : worn;
   }
}
