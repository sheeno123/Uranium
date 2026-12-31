package dev.uranium.distant;

import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.biome.Biome;
import org.jetbrains.annotations.Nullable;

/** Where two biomes meet, the colors of grass, leaves and water go over into each other, like the game does it with real chunks. */
public final class BiomeBlend {
   private static final int LAST_LEVEL = 5;
   private final LandTile tile;
   private final int[] weights;
   private final boolean[] mixed = new boolean[1156];
   private final Map<ColorResolver, int[]> known = new IdentityHashMap<>(4);

   private BiomeBlend(LandTile tile, int radius) {
      this.tile = tile;
      this.weights = weights(tile.step, radius);
   }

   /** Null when there is nothing to mix. */
   public static @Nullable BiomeBlend of(LandTile tile, int radius) {
      if (radius == 0 || tile.level > LAST_LEVEL) {
         return null;
      }

      BiomeBlend blend = new BiomeBlend(tile, tile.step < 4 ? radius : Math.max(radius, tile.step));
      return blend.look() ? blend : null;
   }

   /** How many of the blocks that the game would ask lie in columns this far away, for all blocks of one column together. */
   static int[] weights(int step, int radius) {
      int[] weights = new int[(radius + step - 1) / step + 1];

      for (int block = 0; block < step; block++) {
         for (int other = Math.max(0, block - radius); other <= block + radius; other++) {
            weights[other / step]++;
         }
      }

      return weights;
   }

   private boolean look() {
      Holder<Biome>[] biomes = this.tile.biome;
      Holder<Biome> first = biomes[LandTile.index(0, 0)];
      boolean several = false;

      for (int i = 0; i < biomes.length && !several; i++) {
         several = biomes[i] != first;
      }

      for (int x = 0; x < 32 && several; x++) {
         for (int z = 0; z < 32; z++) {
            int i = LandTile.index(x, z);
            int wideX = this.reach(x);
            int wideZ = this.reach(z);

            for (int dx = -wideX; dx <= wideX; dx++) {
               for (int dz = -wideZ; dz <= wideZ; dz++) {
                  Holder<Biome> other = biomes[i + dx * 34 + dz];
                  this.mixed[i] |= other != null && other != biomes[i];
               }
            }
         }
      }

      return several;
   }

   /** A tile only knows one column of the ones around it. */
   private int reach(int place) {
      return Math.min(this.weights.length - 1, 1 + Math.min(place, 31 - place));
   }

   private int column(int blockX, int blockZ) {
      int x = Math.floorDiv(blockX - this.tile.x, this.tile.step);
      int z = Math.floorDiv(blockZ - this.tile.z, this.tile.step);
      return x >= 0 && z >= 0 && x < 32 && z < 32 ? LandTile.index(x, z) : 0;
   }

   public boolean isMixed(int blockX, int blockZ) {
      return this.mixed[this.column(blockX, blockZ)];
   }

   /** Only where it is mixed. */
   public int color(ColorResolver colors, int blockX, int blockZ) {
      int[] known = this.known.computeIfAbsent(colors, any -> new int[1156]);
      int i = this.column(blockX, blockZ);
      if (known[i] == 0) {
         known[i] = this.mean(colors, blockX, blockZ, i);
      }

      return known[i];
   }

   private int mean(ColorResolver colors, int blockX, int blockZ, int i) {
      int wideX = this.reach(i / 34 - 1);
      int wideZ = this.reach(i % 34 - 1);
      int step = this.tile.step;
      long red = 0L;
      long green = 0L;
      long blue = 0L;
      long all = 0L;

      for (int dx = -wideX; dx <= wideX; dx++) {
         for (int dz = -wideZ; dz <= wideZ; dz++) {
            Holder<Biome> biome = this.tile.biome[i + dx * 34 + dz];
            if (biome != null) {
               int color = colors.getColor(biome.value(), blockX + dx * step, blockZ + dz * step);
               long weight = (long)this.weights[Math.abs(dx)] * this.weights[Math.abs(dz)];
               red += (color >> 16 & 0xFF) * weight;
               green += (color >> 8 & 0xFF) * weight;
               blue += (color & 0xFF) * weight;
               all += weight;
            }
         }
      }

      return 0xFF000000 | (int)(red / all) << 16 | (int)(green / all) << 8 | (int)(blue / all);
   }
}
