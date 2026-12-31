package dev.uranium.distant;

import net.minecraft.util.Mth;
import java.util.Arrays;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

final class Surface {
   static final byte KNOWN = 1;
   static final byte SNOW = 2;
   static final byte SNOWY_CROWN = 4;
   final int size;
   final byte[] flags;
   final short[] ground;
   final short[] water;
   final short[] crown;
   final short[] under;
   final float[] cover;
   final @Nullable BlockState[] top;
   final @Nullable BlockState[] deep;
   final @Nullable BlockState[] wet;
   final @Nullable BlockState[] leaves;
   final @Nullable BlockState[] trunk;
   final @Nullable Holder<Biome>[] biome;
   @Nullable Hollows hollows;
   private static final int HANGS = 24;

   Surface(int size) {
      int columns = size * size;
      this.size = size;
      this.flags = new byte[columns];
      this.ground = new short[columns];
      this.water = new short[columns];
      this.crown = new short[columns];
      this.under = new short[columns];
      this.cover = new float[columns];
      this.top = new BlockState[columns];
      this.deep = new BlockState[columns];
      this.wet = new BlockState[columns];
      this.leaves = new BlockState[columns];
      this.trunk = new BlockState[columns];
      this.biome = new Holder[columns];
      Arrays.fill(this.ground, (short)-32768);
      Arrays.fill(this.water, (short)-32768);
      Arrays.fill(this.crown, (short)-32768);
   }

   static int percent(float cover) {
      return cover <= 0.0F ? 0 : Math.max(1, Math.round(cover * 100.0F));
   }

   int index(int x, int z) {
      return x * this.size + z;
   }

   boolean isKnown(int i) {
      return (this.flags[i] & 1) != 0;
   }

   private boolean isSame(int i, Surface other, int j) {
      return this.flags[i] == other.flags[j]
         && this.ground[i] == other.ground[j]
         && this.water[i] == other.water[j]
         && this.crown[i] == other.crown[j]
         && this.under[i] == other.under[j]
         && this.cover[i] == other.cover[j]
         && this.top[i] == other.top[j]
         && this.deep[i] == other.deep[j]
         && this.wet[i] == other.wet[j]
         && this.leaves[i] == other.leaves[j]
         && this.trunk[i] == other.trunk[j]
         && isSame(this.biome[i], other.biome[j])
         && Hollows.isSame(this.hollows, i, other.hollows, j);
   }

   private void hollow(int i, @Nullable Hollows other, int j) {
      if (other != null && other.has(j)) {
         this.hollows().set(i, other, j);
      } else if (this.hollows != null) {
         this.hollows.clear(i);
      }
   }

   Hollows hollows() {
      if (this.hollows == null) {
         this.hollows = new Hollows(this.flags.length);
      }

      return this.hollows;
   }

   private static boolean isSame(@Nullable Holder<Biome> one, @Nullable Holder<Biome> other) {
      return one == other || one != null && other != null && one.unwrapKey().equals(other.unwrapKey());
   }

   private void set(int i, Surface other, int j) {
      this.flags[i] = other.flags[j];
      this.ground[i] = other.ground[j];
      this.water[i] = other.water[j];
      this.crown[i] = other.crown[j];
      this.under[i] = other.under[j];
      this.cover[i] = other.cover[j];
      this.top[i] = other.top[j];
      this.deep[i] = other.deep[j];
      this.wet[i] = other.wet[j];
      this.leaves[i] = other.leaves[j];
      this.trunk[i] = other.trunk[j];
      this.biome[i] = other.biome[j];
      this.hollow(i, other.hollows, j);
   }

   boolean put(Surface part, int atX, int atZ) {
      boolean changed = false;

      for (int x = 0; x < part.size; x++) {
         for (int z = 0; z < part.size; z++) {
            int to = this.index(atX + x, atZ + z);
            int from = part.index(x, z);
            if (part.isKnown(from) && !this.isSame(to, part, from)) {
               this.set(to, part, from);
               changed = true;
            }
         }
      }

      return changed;
   }

   boolean shrink(int level, int x, int z, Surface fine, int fineX, int fineZ) {
      int first = level > 2 ? (level & 1) * 3 : 0;
      int best = -1;
      int known = 0;
      float cover = 0.0F;
      float crowns = 0.0F;
      float unders = 0.0F;
      int tallest = -1;
      int trunk = -1;

      for (int i = 0; i < 4; i++) {
         int part = i ^ first;
         int from = fine.index(fineX + (part & 1), fineZ + (part >> 1));
         if (fine.isKnown(from)) {
            known++;
            best = best < 0 ? from : best;
            if (fine.cover[from] > 0.0F) {
               cover += fine.cover[from];
               crowns += fine.cover[from] * fine.crown[from];
               unders += fine.cover[from] * fine.under[from];
               tallest = tallest >= 0 && fine.crown[from] <= fine.crown[tallest] ? tallest : from;
               trunk = fine.trunk[from] != null ? from : trunk;
            }
         }
      }

      if (known == 0) {
         return false;
      }

      Surface result = new Surface(1);
      result.set(0, fine, best);
      result.cover[0] = percent(cover / known) / 100.0F;
      result.leaves[0] = null;
      result.trunk[0] = null;
      result.crown[0] = -32768;
      result.under[0] = 0;
      result.flags[0] = (byte)(result.flags[0] & -5);
      if (tallest >= 0) {
         result.leaves[0] = fine.leaves[tallest];
         result.crown[0] = (short)Math.round((crowns / cover + fine.crown[tallest]) / 2.0F);
         result.under[0] = (short)Math.round(unders / cover);
         result.trunk[0] = trunk < 0 ? null : fine.trunk[trunk];
         result.flags[0] = (byte)(result.flags[0] | (byte)(fine.flags[tallest] & 4));
      }

      int to = this.index(x, z);
      if (this.isSame(to, result, 0)) {
         return false;
      }

      this.set(to, result, 0);
      return true;
   }

   void show(int from, LandTile tile, int to) {
      boolean drawn = this.cover[from] > 0.0F && this.cover[from] >= LandPlants.visibleCover(tile.step);
      int surface = Math.max(this.ground[from], this.water[from]);
      tile.simple[to] = true;
      tile.seen[to] = true;
      tile.ground[to] = this.ground[from];
      tile.water[to] = this.water[from];
      tile.top[to] = this.top[from];
      tile.deep[to] = this.deep[from];
      tile.wet[to] = this.wet[from];
      tile.snow[to] = (this.flags[from] & 2) != 0;
      tile.biome[to] = this.biome[from];
      tile.leaves[to] = this.leaves[from];
      tile.cover[to] = this.cover[from];
      tile.trunk[to] = null;
      tile.crown[to] = -32768;
      if (drawn && this.crown[from] > surface) {
         boolean coarse = tile.step > 2;
         tile.crown[to] = this.crown[from];
         tile.under[to] = (short)(coarse && this.under[from] - surface <= 24 ? surface + 1 : Mth.clamp(this.under[from], surface + 1, this.crown[from]));
         tile.trunk[to] = coarse ? null : this.trunk[from];
         tile.snowyCrown[to] = (this.flags[from] & 4) != 0;
      }

      if (this.hollows != null && this.hollows.has(from)) {
         tile.hollows().set(to, this.hollows, from);
      } else if (tile.hollows != null) {
         tile.hollows.clear(to);
      }
   }
}
