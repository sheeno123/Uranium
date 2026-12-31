package dev.uranium.mixin.world.saved_items;

import dev.uranium.world.SavedItems;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemStack.class)
abstract class ItemStackMixin {
   @Inject(method = "save(Lnet/minecraft/core/HolderLookup$Provider;Lnet/minecraft/nbt/Tag;)Lnet/minecraft/nbt/Tag;", at = @At("HEAD"), cancellable = true)
   private void uranium$likeTheLast(HolderLookup.Provider registries, Tag before, CallbackInfoReturnable<Tag> cir) {
      Tag tag = SavedItems.of((ItemStack)(Object)this, before);
      if (tag != null) {
         cir.setReturnValue(tag);
      }
   }

   @Inject(method = "save(Lnet/minecraft/core/HolderLookup$Provider;Lnet/minecraft/nbt/Tag;)Lnet/minecraft/nbt/Tag;", at = @At("RETURN"))
   private void uranium$learn(HolderLookup.Provider registries, Tag before, CallbackInfoReturnable<Tag> cir) {
      SavedItems.learn((ItemStack)(Object)this, before, cir.getReturnValue());
   }

   @Inject(method = "save(Lnet/minecraft/core/HolderLookup$Provider;)Lnet/minecraft/nbt/Tag;", at = @At("HEAD"), cancellable = true)
   private void uranium$aloneLikeTheLast(HolderLookup.Provider registries, CallbackInfoReturnable<Tag> cir) {
      Tag tag = SavedItems.of((ItemStack)(Object)this, new CompoundTag());
      if (tag != null) {
         cir.setReturnValue(tag);
      }
   }
}
