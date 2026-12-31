package dev.uranium.distant;

import it.unimi.dsi.fastutil.objects.Reference2IntOpenHashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

final class SurfaceFile {
   private static final int VERSION = 1;

   private SurfaceFile() {
   }

   static CompoundTag write(Surface surface) {
      CompoundTag tag = new CompoundTag();
      tag.putInt("version", 1);
      tag.putByteArray("flags", surface.flags);
      tag.putByteArray("ground", bytes(surface.ground));
      tag.putByteArray("water", bytes(surface.water));
      tag.putByteArray("crown", bytes(surface.crown));
      tag.putByteArray("under", bytes(surface.under));
      byte[] cover = new byte[surface.cover.length];

      for (int i = 0; i < cover.length; i++) {
         cover[i] = (byte)Surface.percent(surface.cover[i]);
      }

      tag.putByteArray("cover", cover);
      SurfaceFile.Names<BlockState> blocks = new SurfaceFile.Names<>(block -> (Tag)BlockState.CODEC.encodeStart(NbtOps.INSTANCE, block).getOrThrow(false, message -> {
      }));
      tag.putByteArray("top", blocks.numbers(surface.top));
      tag.putByteArray("deep", blocks.numbers(surface.deep));
      tag.putByteArray("wet", blocks.numbers(surface.wet));
      tag.putByteArray("leaves", blocks.numbers(surface.leaves));
      tag.putByteArray("trunk", blocks.numbers(surface.trunk));
      Hollows hollows = surface.hollows;
      if (hollows != null) {
         tag.putByteArray("hollow_roof", bytes(hollows.roof));
         tag.putByteArray("hollow_ground", bytes(hollows.ground));
         tag.putByteArray("hollow_water", bytes(hollows.water));
         tag.putByteArray("hollow_top", blocks.numbers(hollows.top));
         tag.putByteArray("hollow_wet", blocks.numbers(hollows.wet));
      }

      tag.put("blocks", blocks.names);
      SurfaceFile.Names<Holder<Biome>> biomes = new SurfaceFile.Names<>(biome -> StringTag.valueOf(biome.unwrapKey().orElseThrow().location().toString()));
      tag.putByteArray("biome", biomes.numbers(surface.biome));
      tag.put("biomes", biomes.names);
      return tag;
   }

   static @Nullable Surface read(CompoundTag tag, int size, HolderGetter<Biome> biomes) {
      int columns = size * size;
      if (tag.getInt("version") != 1) {
         return null;
      }

      Surface surface = new Surface(size);
      byte[] cover = tag.getByteArray("cover");
      byte[] flags = tag.getByteArray("flags");
      if (cover.length == columns
         && flags.length == columns
         && shorts(tag, "ground", surface.ground)
         && shorts(tag, "water", surface.water)
         && shorts(tag, "crown", surface.crown)
         && shorts(tag, "under", surface.under)) {
         System.arraycopy(flags, 0, surface.flags, 0, columns);

         for (int i = 0; i < columns; i++) {
            surface.cover[i] = cover[i] / 100.0F;
         }

         List<BlockState> blocks = tag.getList("blocks", Tag.TAG_COMPOUND)
            .stream()
            .map(name -> (BlockState)BlockState.CODEC.parse(NbtOps.INSTANCE, name).result().orElse(null))
            .toList();
         List<Holder<Biome>> places = new ArrayList<>();

         for (Tag name : tag.getList("biomes", Tag.TAG_STRING)) {
            ResourceLocation id = ResourceLocation.tryParse(name.getAsString());
            places.add(id == null ? null : biomes.get(ResourceKey.create(Registries.BIOME, id)).orElse(null));
         }

         boolean complete = things(tag, "top", blocks, surface.top)
            & things(tag, "deep", blocks, surface.deep)
            & things(tag, "wet", blocks, surface.wet)
            & things(tag, "leaves", blocks, surface.leaves)
            & things(tag, "trunk", blocks, surface.trunk)
            & things(tag, "biome", places, surface.biome);
         if (!complete) {
            return null;
         }

         for (int i = 0; i < columns; i++) {
            boolean ground = surface.ground[i] == -32768 || surface.top[i] != null && surface.deep[i] != null;
            boolean water = surface.water[i] == -32768 || surface.wet[i] != null;
            if (!ground || !water || surface.biome[i] == null) {
               surface.flags[i] = 0;
            }

            if (surface.leaves[i] == null) {
               surface.cover[i] = 0.0F;
            }
         }

         surface.hollows = hollows(tag, columns, blocks);
         return surface;
      } else {
         return null;
      }
   }

   private static @Nullable Hollows hollows(CompoundTag tag, int columns, List<BlockState> blocks) {
      Hollows hollows = new Hollows(columns);
      boolean complete = shorts(tag, "hollow_roof", hollows.roof)
         && shorts(tag, "hollow_ground", hollows.ground)
         && shorts(tag, "hollow_water", hollows.water)
         && things(tag, "hollow_top", blocks, hollows.top)
         && things(tag, "hollow_wet", blocks, hollows.wet);
      if (!complete) {
         return null;
      }

      for (int i = 0; i < columns; i++) {
         if (hollows.ground[i] != -32768 && hollows.top[i] == null || hollows.water[i] != -32768 && hollows.wet[i] == null) {
            hollows.clear(i);
         }
      }

      return hollows;
   }

   private static byte[] bytes(short[] values) {
      byte[] bytes = new byte[values.length * 2];

      for (int i = 0; i < values.length; i++) {
         bytes[i] = (byte)values[i];
         bytes[values.length + i] = (byte)(values[i] >> 8);
      }

      return bytes;
   }

   private static boolean shorts(CompoundTag tag, String name, short[] to) {
      byte[] bytes = tag.getByteArray(name);
      if (bytes.length != to.length * 2) {
         return false;
      }

      for (int i = 0; i < to.length; i++) {
         to[i] = (short)(bytes[i] & 0xFF | bytes[to.length + i] << 8);
      }

      return true;
   }

   private static <T> boolean things(CompoundTag tag, String name, List<T> all, @Nullable T[] to) {
      short[] numbers = new short[to.length];
      if (!shorts(tag, name, numbers)) {
         return false;
      }

      for (int i = 0; i < to.length; i++) {
         int number = numbers[i] & '\uffff';
         to[i] = number != 0 && number <= all.size() ? all.get(number - 1) : null;
      }

      return true;
   }

   private static final class Names<T> {
      private final ListTag names = new ListTag();
      private final Reference2IntOpenHashMap<T> numbers = new Reference2IntOpenHashMap();
      private final Function<T, Tag> write;

      Names(Function<T, Tag> write) {
         this.write = write;
      }

      byte[] numbers(@Nullable T[] things) {
         short[] result = new short[things.length];

         for (int i = 0; i < things.length; i++) {
            T thing = things[i];
            if (thing != null) {
               int number = this.numbers.getInt(thing);
               if (number == 0) {
                  this.names.add(this.write.apply(thing));
                  number = this.names.size();
                  this.numbers.put(thing, number);
               }

               result[i] = (short)number;
            }
         }

         return SurfaceFile.bytes(result);
      }
   }
}
