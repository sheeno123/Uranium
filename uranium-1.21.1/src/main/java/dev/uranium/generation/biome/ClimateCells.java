package dev.uranium.generation.biome;

import it.unimi.dsi.fastutil.ints.AbstractIntList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntRBTreeSet;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

final class ClimateCells {
   private static final int STRIDE = 16;
   private static final int[] AXES = new int[]{0, 1, 2, 3, 5};
   private static final int DEPTH = 4;
   private static final int OFFSET = 6;
   private static final int MOST_CELLS = 1048576;
   private static final int MOST_LEAVES = 24;
   private static final int[] TOO_MANY = new int[0];
   private static final int LOWEST = -32768;
   private static final int VALUES = 65536;
   private static final int SHIFT = 4;
   private final int[] limits;
   private final int[] leaves;
   private final int[][] groups;
   private final int[][] edges;
   private final short[][] below = new short[AXES.length][];
   private final long[][][] around = new long[AXES.length][][];
   private final ClimateCells.Cell[] cells;

   private ClimateCells(int[] limits, int[] leaves, int[][] edges, int count) {
      this.limits = limits;
      this.leaves = leaves;
      this.edges = edges;
      this.cells = new ClimateCells.Cell[count];

      for (int i = 0; i < AXES.length; i++) {
         this.below[i] = new short[4096];

         for (int at = 0; at < this.below[i].length; at++) {
            this.below[i][at] = (short)band(edges[i], -32768 + (at << 4));
         }
      }

      this.groups = Arrays.stream(leaves)
         .boxed()
         .collect(Collectors.groupingBy(leafx -> List.of(this.low(leafx, 4), this.high(leafx, 4), this.low(leafx, 6), this.high(leafx, 6))))
         .values()
         .stream()
         .map(IntArrayList::new)
         .map(AbstractIntList::toIntArray)
         .toArray(int[][]::new);

      for (int i = 0; i < AXES.length; i++) {
         this.around[i] = new long[edges[i].length + 1][leaves.length + 63 >> 6];

         for (int leaf = 0; leaf < leaves.length; leaf++) {
            for (int band = band(edges[i], this.low(leaves[leaf], AXES[i])); band < band(edges[i], this.high(leaves[leaf], AXES[i])); band++) {
               this.around[i][band][leaf >> 6] = this.around[i][band][leaf >> 6] | 1L << leaf;
            }
         }
      }
   }

   private int low(int leaf, int axis) {
      return this.limits[leaf * 16 + axis * 2];
   }

   private int high(int leaf, int axis) {
      return this.limits[leaf * 16 + axis * 2 + 1];
   }

   static ClimateCells of(int[] limits, int[] leaves) {
      int[][] edges = new int[AXES.length][];
      long count = 1L;

      for (int i = 0; i < AXES.length; i++) {
         IntRBTreeSet all = new IntRBTreeSet();

         for (int leaf : leaves) {
            all.add(limits[leaf * 16 + AXES[i] * 2]);
            all.add(limits[leaf * 16 + AXES[i] * 2 + 1]);
         }

         edges[i] = all.toIntArray();
         count *= edges[i].length + 1;
         if (count > 1048576L) {
            return null;
         }
      }

      return new ClimateCells(limits, leaves, edges, (int)count);
   }

   ClimateCells.Cell find(int temperature, int humidity, int continentalness, int erosion, int weirdness) {
      int a = this.band(0, temperature);
      int b = this.band(1, humidity);
      int c = this.band(2, continentalness);
      int d = this.band(3, erosion);
      int e = this.band(4, weirdness);
      int index = (((a * (this.edges[1].length + 1) + b) * (this.edges[2].length + 1) + c) * (this.edges[3].length + 1) + d) * (this.edges[4].length + 1) + e;
      ClimateCells.Cell cell = this.cells[index];
      if (cell == null) {
         this.cells[index] = cell = this.create(new int[]{a, b, c, d, e});
      }

      return cell;
   }

   private int band(int axis, int value) {
      int[] edges = this.edges[axis];
      int at = value - -32768;
      if (at >= 0 && at < 65536) {
         int band = this.below[axis][at >> 4];

         while (band < edges.length && edges[band] <= value) {
            band++;
         }

         return band;
      } else {
         return band(edges, value);
      }
   }

   private static int band(int[] edges, int value) {
      int low = 0;
      int high = edges.length;

      while (low < high) {
         int middle = low + high >>> 1;
         if (edges[middle] <= value) {
            low = middle + 1;
         } else {
            high = middle;
         }
      }

      return low;
   }

   private ClimateCells.Cell create(int[] at) {
      int[] from = new int[at.length];
      int[] to = new int[at.length];

      for (int i = 0; i < at.length; i++) {
         from[i] = at[i] == 0 ? Integer.MIN_VALUE : this.edges[i][at[i] - 1];
         to[i] = at[i] == this.edges[i].length ? Integer.MAX_VALUE : this.edges[i][at[i]];
      }

      IntArrayList best = new IntArrayList();

      for (int word = 0; word < this.around[0][0].length; word++) {
         long bits = -1L;

         for (int i = 0; i < at.length; i++) {
            bits &= this.around[i][at[i]][word];
         }

         while (bits != 0L) {
            this.add(this.leaves[word * 64 + Long.numberOfTrailingZeros(bits)], best, from, to);
            bits &= bits - 1L;
         }
      }

      int[] first = best.toIntArray();

      for (int[] group : this.groups) {
         if (!Arrays.stream(first).anyMatch(leaf -> this.isNeverFurther(leaf, group[0]))) {
            for (int i = 0; i < group.length && best.size() <= 24; i++) {
               if (!best.contains(group[i])) {
                  this.add(group[i], best, from, to);
               }
            }
         }
      }

      return new ClimateCells.Cell(from, to, best.size() > 24 ? TOO_MANY : best.toIntArray());
   }

   private void add(int leaf, IntArrayList best, int[] from, int[] to) {
      if (!this.isBeaten(leaf, best, from, to)) {
         best.add(leaf);
      }
   }

   private boolean isNeverFurther(int leaf, int other) {
      return this.low(leaf, 4) <= this.low(other, 4) && this.high(leaf, 4) >= this.high(other, 4) && this.offset(leaf) <= this.offset(other);
   }

   private long offset(int leaf) {
      return ClimateTree.square(this.low(leaf, 6), this.high(leaf, 6), 0);
   }

   private boolean isBeaten(int leaf, IntArrayList best, int[] from, int[] to) {
      for (int i = 0; i < best.size(); i++) {
         if (this.beats(best.getInt(i), leaf, from, to)) {
            return true;
         }
      }

      return false;
   }

   private boolean beats(int leaf, int other, int[] from, int[] to) {
      if (!this.isNeverFurther(leaf, other)) {
         return false;
      }

      boolean better = this.offset(leaf) < this.offset(other);

      for (int i = 0; i < AXES.length; i++) {
         int low = this.low(leaf, AXES[i]);
         int high = this.high(leaf, AXES[i]);
         int otherLow = this.low(other, AXES[i]);
         int otherHigh = this.high(other, AXES[i]);
         boolean below = high <= from[i];
         boolean above = low >= to[i];
         boolean otherBelow = otherHigh <= from[i];
         boolean otherAbove = otherLow >= to[i];
         if (!below && !above) {
            better |= otherBelow || otherAbove;
         } else if (below && otherBelow && high >= otherHigh) {
            better |= high > otherHigh;
         } else {
            if (!above || !otherAbove || low > otherLow) {
               return false;
            }

            better |= low < otherLow;
         }
      }

      return better;
   }

   record Cell(int[] from, int[] to, int[] leaves) {
      boolean has(int temperature, int humidity, int continentalness, int erosion, int weirdness) {
         int[] from = this.from;
         int[] to = this.to;
         return temperature >= from[0]
            && temperature < to[0]
            && humidity >= from[1]
            && humidity < to[1]
            && continentalness >= from[2]
            && continentalness < to[2]
            && erosion >= from[3]
            && erosion < to[3]
            && weirdness >= from[4]
            && weirdness < to[4];
      }
   }
}
