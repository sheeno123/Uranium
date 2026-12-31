package dev.uranium.distant;

import java.util.Arrays;
import org.jetbrains.annotations.Nullable;

public final class LandQuads {
   public static final int NORTH = 0;
   public static final int WEST = 1;
   public static final int UP = 2;
   public static final int EAST = 3;
   public static final int SOUTH = 4;
   public static final int DIRECTIONS = 5;
   public static final int DOWN = 5;
   public static final int SEAM = 6;
   public static final int WATER = 7;
   private static final int GROUPS = 8;
   private static final int WATER_TOP = 5;
   private static final int CEILING = 6;
   public static final int LOWEST = -2048;
   public static final int TALLEST = 1023;
   final long @Nullable [] quads;
   final int[] starts;
   final int bottom;
   final int top;
   private final int floor;

   private LandQuads(long @Nullable [] quads, int[] starts, int bottom, int top, int floor) {
      this.quads = quads;
      this.starts = starts;
      this.bottom = bottom;
      this.top = top;
      this.floor = floor;
   }

   public static LandQuads none() {
      return new LandQuads.Builder().build();
   }

   public int count() {
      return this.starts[8];
   }

   public LandQuads withoutQuads() {
      return new LandQuads(null, this.starts, this.bottom, this.top, this.floor);
   }

   public long quad(int index) {
      return this.quads[index];
   }

   public int start(int direction) {
      return this.starts[direction];
   }

   public int seams() {
      return this.starts[7] - this.starts[6];
   }

   public int bottom() {
      return this.bottom;
   }

   public int top() {
      return this.top;
   }

   public int floor() {
      return this.floor;
   }

   static long flat(int x, int z, int sizeX, int sizeZ, int y, int color, int dark, boolean water, boolean glows) {
      int light = glows ? 9 : dark >> 8;
      return pack(x, z, sizeX, sizeZ, y, water ? 5 : 2, dark & 0xFF | (light & 15) << 8, color, light);
   }

   static long ceiling(int x, int z, int sizeX, int sizeZ, int y, int color, int dark, boolean glows) {
      int light = glows ? 9 : dark >> 8;
      return pack(x, z, sizeX, sizeZ, y, 6, dark & 0xFF | (light & 15) << 8, color, light);
   }

   static long wall(int direction, int x, int z, int length, int top, int bottom, int color, boolean water, boolean stands, int shade, boolean glows) {
      int light = glows ? 9 : shade;
      return pack(x, z, length, (stands ? 3 : 1) + 4 * (light & 7), top, direction, top - bottom | (light & 8) << 7 | (water ? 2048 : 0), color, light);
   }

   static long trunk(int direction, int x, int z, int top, int bottom, int color, boolean glows) {
      int light = glows ? 9 : 0;
      return pack(x, z, 1, 2 + 4 * (light & 7), top, direction, top - bottom | (light & 8) << 7, color, light);
   }

   private static long pack(int x, int z, int width, int length, int y, int kind, int tall, int color, int light) {
      long first = x | z << 5 | width - 1 << 10 | length - 1 << 15 | y - -2048 << 20;
      long second = kind | tall << 3 | color << 15 | (light > 15 ? Integer.MIN_VALUE : 0);
      return first & 4294967295L | second << 32;
   }

   static final class Builder {
      private final long[][] quads = new long[8][256];
      private final int[] counts = new int[8];
      private int bottom = Integer.MAX_VALUE;
      private int top = Integer.MIN_VALUE;
      int floor = -2048;

      void add(int direction, long quad, int bottom, int top) {
         int count = this.counts[direction]++;
         if (count == this.quads[direction].length) {
            this.quads[direction] = Arrays.copyOf(this.quads[direction], count * 2);
         }

         this.quads[direction][count] = quad;
         this.bottom = Math.min(this.bottom, bottom);
         this.top = Math.max(this.top, top);
      }

      LandQuads build() {
         int[] starts = new int[9];

         for (int i = 0; i < 8; i++) {
            starts[i + 1] = starts[i] + this.counts[i];
         }

         long[] all = new long[starts[8]];

         for (int i = 0; i < 8; i++) {
            System.arraycopy(this.quads[i], 0, all, starts[i], this.counts[i]);
         }

         return new LandQuads(all, starts, this.bottom, this.top, this.floor);
      }
   }
}
