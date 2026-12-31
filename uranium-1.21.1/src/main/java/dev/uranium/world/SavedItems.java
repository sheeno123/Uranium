package dev.uranium.world;

import java.util.concurrent.ConcurrentHashMap;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** How stacks without anything special are saved. The game writes the first one of each item, and only if nothing else is in there, others are written like it. */
public final class SavedItems {
   private static final ConcurrentHashMap<Item, StringTag> NAMES = new ConcurrentHashMap<>();

   private SavedItems() {
   }

   /** The game refuses to save more than 99. */
   private static boolean isPlain(ItemStack stack) {
      return !stack.isEmpty() && stack.getCount() <= 99 && stack.getComponentsPatch().isEmpty();
   }

   /** Null when the game has to do it itself. */
   public static @Nullable Tag of(ItemStack stack, Tag before) {
      // containers only have the number of the slot in there
      if (!(before instanceof CompoundTag tag) || tag.size() > 1 || !isPlain(stack)) {
         return null;
      }

      StringTag name = NAMES.get(stack.getItem());
      return name == null ? null : write(stack, tag, name);
   }

   private static CompoundTag write(ItemStack stack, CompoundTag before, StringTag name) {
      CompoundTag tag = before.copy();
      tag.put("id", name);
      tag.putInt("count", stack.getCount());
      return tag;
   }

   public static void learn(ItemStack stack, Tag before, Tag written) {
      if (written instanceof CompoundTag tag && before instanceof CompoundTag old && old.size() <= 1 && !NAMES.containsKey(stack.getItem())
         && tag.get("id") instanceof StringTag name && isPlain(stack) && write(stack, old, name).equals(tag)) {
         NAMES.put(stack.getItem(), name);
      }
   }
}
