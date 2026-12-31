package dev.uranium.client.mixin.menus.replace_vanilla_screens;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.authlib.GameProfile;
import dev.uranium.client.menu.page.MenuStyle;
import dev.uranium.client.menu.page.skin.Wardrobe;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(PlayerInfo.class)
abstract class PlayerInfoMixin {
   @Shadow
   @Final
   private GameProfile profile;

   @Unique
   private boolean uranium$isDressed() {
      return MenuStyle.isUranium() && Wardrobe.dresses(this.profile);
   }

   @ModifyReturnValue(method = "getSkinLocation", at = @At("RETURN"))
   private ResourceLocation uranium$skin(ResourceLocation skin) {
      return this.uranium$isDressed() ? Wardrobe.skin(skin) : skin;
   }

   @ModifyReturnValue(method = "getModelName", at = @At("RETURN"))
   private String uranium$model(String model) {
      return this.uranium$isDressed() ? Wardrobe.model(model) : model;
   }

   @ModifyReturnValue(method = "getCapeLocation", at = @At("RETURN"))
   private ResourceLocation uranium$cape(ResourceLocation cape) {
      return this.uranium$isDressed() ? Wardrobe.cape(cape) : cape;
   }

   @ModifyReturnValue(method = "getElytraLocation", at = @At("RETURN"))
   private ResourceLocation uranium$wings(ResourceLocation wings) {
      return this.uranium$isDressed() ? Wardrobe.wings(wings) : wings;
   }
}