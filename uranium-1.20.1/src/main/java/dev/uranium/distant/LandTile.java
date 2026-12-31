package dev.uranium.distant;

import java.util.Arrays;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public final class LandTile {
   public static final int SIZE = 32;
   public static final int WIDE = 34;
   public static final int NONE = -32768;
   public static final int DEEP = 5;
   static final int SAME = 1;
   static final int WET = 2;
   static final int EMPTY = 3;
   static final int BELOW = 16;
   public final int x;
   public final int z;
   public final int level;
   public final int step;
   public final boolean quick;
   final short[] ground = new short[1156];
   final short[] water = new short[1156];
   final @Nullable BlockState[] top = new BlockState[1156];
   final @Nullable BlockState[] deep = new BlockState[1156];
   final boolean[] snow = new boolean[1156];
   final @Nullable BlockState[] wet = new BlockState[1156];
   final @Nullable Holder<Biome>[] biome = new Holder[1156];
   final short[] crown = new short[1156];
   final short[] under = new short[1156];
   final @Nullable BlockState[] leaves = new BlockState[1156];
   final float[] cover = new float[1156];
   final @Nullable BlockState[] trunk = new BlockState[1156];
   final boolean[] snowyCrown = new boolean[1156];
   final boolean[] simple = new boolean[1156];
   final boolean[] seen = new boolean[1156];
   @Nullable Hollows hollows;
   private short @Nullable [] iceBottom;
   private short @Nullable [] iceBed;
   int sea;

   void iceberg(int i, int bottom, int bed) {
      if (this.iceBottom == null) {
         this.iceBottom = new short[1156];
         this.iceBed = new short[1156];
         Arrays.fill(this.iceBottom, (short)-32768);
      }

      this.iceBottom[i] = (short)bottom;
      this.iceBed[i] = (short)bed;
   }

   boolean isIceberg(int i) {
      return this.iceBottom != null && this.iceBottom[i] != -32768 && this.iceBed[i] < this.ground[i];
   }

   int iceBottom(int i) {
      return this.iceBottom[i];
   }

   int bed(int i) {
      return this.isIceberg(i) ? this.iceBed[i] : this.ground[i];
   }

   Hollows hollows() {
      if (this.hollows == null) {
         this.hollows = new Hollows(1156);
      }

      return this.hollows;
   }

   void closeCaves() {
      Hollows hollows = this.hollows;
      if (hollows != null) {
         int[] open = new int[1156];
         boolean[] done = new boolean[1156];
         int count = 0;

         for (int x = 0; x < 34; x++) {
            for (int z = 0; z < 34; z++) {
               int i = x * 34 + z;
               boolean edge = x == 0 || z == 0 || x == 33 || z == 33;
               if (hollows.has(i) && (edge || this.isOpen(i, i - 34) || this.isOpen(i, i + 34) || this.isOpen(i, i - 1) || this.isOpen(i, i + 1))) {
                  done[i] = true;
                  open[count++] = i;
               }
            }
         }

         while (count > 0) {
            int i = open[--count];

            for (int side = 0; side < 4; side++) {
               int next = i + (side == 0 ? -34 : (side == 1 ? 34 : (side == 2 ? -1 : 1)));
               boolean outside = next < 0 || next >= done.length || side >= 2 && next / 34 != i / 34;
               if (!outside
                  && !done[next]
                  && hollows.has(next)
                  && Math.max(hollows.surface(i), hollows.surface(next)) + 1 < Math.min(hollows.roof[i], hollows.roof[next])) {
                  done[next] = true;
                  open[count++] = next;
               }
            }
         }

         boolean some = false;

         for (int i = 0; i < done.length; i++) {
            some |= done[i];
            if (!done[i]) {
               hollows.clear(i);
            }
         }

         this.hollows = some ? hollows : null;
      }
   }

   private boolean isOpen(int i, int next) {
      return Math.max(this.ground[next], this.water[next]) + 1 < this.hollows.roof[i];
   }

   public void show(KnownLand known) {
      known.show(this);
   }

   public LandTile(int level, int tileX, int tileZ) {
      this(level, tileX, tileZ, false);
   }

   public LandTile(int level, int tileX, int tileZ, boolean quick) {
      this.quick = quick && level <= 2;
      this.level = level;
      this.step = 1 << level;
      this.x = tileX * 32 << level;
      this.z = tileZ * 32 << level;
      Arrays.fill(this.ground, (short)-32768);
      Arrays.fill(this.water, (short)-32768);
      Arrays.fill(this.crown, (short)-32768);
   }

   public static int index(int x, int z) {
      return (x + 1) * 34 + z + 1;
   }

   public int blockX(int x) {
      return this.x + x * this.step + (this.step >= 8 ? this.step >> 1 : 0);
   }

   public int blockZ(int z) {
      return this.z + z * this.step + (this.step >= 8 ? this.step >> 1 : 0);
   }

   public int ground(int x, int z) {
      return this.ground[index(x, z)];
   }

   public int water(int x, int z) {
      return this.water[index(x, z)];
   }

   public @Nullable BlockState top(int x, int z) {
      return this.top[index(x, z)];
   }

   public @Nullable BlockState deep(int x, int z) {
      return this.deep[index(x, z)];
   }

   public @Nullable BlockState wet(int x, int z) {
      return this.wet[index(x, z)];
   }

   public boolean snow(int x, int z) {
      return this.snow[index(x, z)];
   }

   public int under(int x, int z) {
      return this.under[index(x, z)];
   }

   public @Nullable BlockState leaves(int x, int z) {
      return this.leaves[index(x, z)];
   }

   public @Nullable Holder<Biome> biome(int x, int z) {
      return this.biome[index(x, z)];
   }
}
