package dev.uranium.client.mixin.menus.replace_vanilla_screens;

import dev.uranium.client.menu.page.Replaceable;
import net.minecraft.client.gui.screens.Screen;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(Screen.class)
abstract class ScreenMixin implements Replaceable {
   @Unique
   private @Nullable Screen uranium$page;
   @Unique
   private boolean uranium$wanted;

   @Override
   public @Nullable Screen uranium$page() {
      return this.uranium$page;
   }

   @Override
   public void uranium$setPage(Screen page) {
      this.uranium$page = page;
   }

   @Override
   public boolean uranium$isWanted() {
      return this.uranium$wanted;
   }

   @Override
   public void uranium$want() {
      this.uranium$wanted = true;
   }
}