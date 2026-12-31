package dev.uranium.distant;

import java.util.Arrays;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.SnowyDirtBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public final class LandMesher {
   private static final int SIZE = 32;
   static final int CRUST = 4;
   static final int SEAM = 8;
   private static final int LAST_SEAM = 2;
   static final int THIN = 16;
   private static final int SKIRT = 32;
   private static final int NOTHING = Integer.MIN_VALUE;
   private static final int IN_SHADE = 256;
   private final LandTile tile;
   private final LandColors colors;
   private final LandQuads.Builder quads = new LandQuads.Builder();
   private final int[] surface = new int[1156];
   private final int[] ground = new int[1156];
   private final @Nullable Hollows hollows;
   private final int[] below;
   private final boolean[] low = new boolean[1156];

   private LandMesher(LandTile tile, LandColors colors) {
      this.tile = tile;
      this.colors = colors;
      this.hollows = tile.hollows;
      this.below = new int[this.hollows == null ? 0 : 1156];

      for (int i = 0; i < this.below.length; i++) {
         int highest = this.hollows.surface(i);
         this.below[i] = highest == -32768 ? Integer.MIN_VALUE : highest + 1;
      }

      for (int i = 0; i < this.surface.length; i++) {
         int highest = Math.max(tile.ground[i], tile.water[i]);
         this.ground[i] = highest == -32768 ? Integer.MIN_VALUE : highest + 1;
         boolean bush = tile.crown[i] != -32768 && tile.under[i] <= this.ground[i] && this.ground[i] != Integer.MIN_VALUE;
         this.surface[i] = bush ? tile.crown[i] + 1 : this.ground[i];
         this.low[i] = !bush && this.isWet(i) && tile.wet[i].getBlock() instanceof LiquidBlock;
      }
   }

   public static LandQuads mesh(LandTile tile, LandColors colors) {
      colors.start(tile);
      LandMesher mesher = new LandMesher(tile, colors);
      mesher.tops();
      mesher.walls(0, 0, -1);
      mesher.walls(4, 0, 1);
      mesher.walls(1, -1, 0);
      mesher.walls(3, 1, 0);
      mesher.crowns();
      if (mesher.hollows != null) {
         mesher.hollowFlats();
         mesher.hollowWalls(0, 0, -1);
         mesher.hollowWalls(4, 0, 1);
         mesher.hollowWalls(1, -1, 0);
         mesher.hollowWalls(3, 1, 0);
      }

      mesher.quads.floor = mesher.floor();
      return mesher.quads.build();
   }

   private boolean isHollow(int i) {
      return this.hollows != null && this.hollows.has(i);
   }

   private int beside(int i, int top) {
      return this.isHollow(i) && top <= this.hollows.roof[i] ? this.below[i] : this.surface[i];
   }

   private boolean isLowBelow(int i) {
      return this.hollows.isWet(i) && this.hollows.wet[i].getBlock() instanceof LiquidBlock;
   }

   private boolean isWet(int i) {
      return this.tile.water[i] != -32768 && this.tile.water[i] > this.tile.ground[i];
   }

   private boolean isBush(int i) {
      return this.surface[i] != this.ground[i];
   }

   private boolean isCrown(int i) {
      return this.tile.crown[i] != -32768 && this.ground[i] != Integer.MIN_VALUE && this.tile.under[i] > this.ground[i];
   }

   static boolean glows(@Nullable BlockState block) {
      return LandLight.glows(block);
   }

   private int crownColor(int x, int z) {
      int i = LandTile.index(x, z);
      return this.colors
         .top(this.tile.snowyCrown[i] ? Blocks.SNOW.defaultBlockState() : this.tile.leaves[i], this.tile.biome[i], this.tile.blockX(x), this.tile.blockZ(z));
   }

   private int topColor(int x, int z) {
      int i = LandTile.index(x, z);
      if (this.isBush(i)) {
         return this.crownColor(x, z);
      }

      int color = this.groundColor(x, z);
      return this.tile.leaves[i] != null && this.tile.crown[i] == -32768 ? this.colors.mix(color, this.crownColor(x, z), this.tile.cover[i]) : color;
   }

   private int groundColor(int x, int z) {
      int i = LandTile.index(x, z);
      int blockX = this.tile.blockX(x);
      int blockZ = this.tile.blockZ(z);
      Holder<Biome> biome = this.tile.biome[i];
      BlockState top = this.tile.snow[i] ? Blocks.SNOW.defaultBlockState() : this.tile.top[i];
      int ground = top == null ? 0 : this.colors.top(top, biome, blockX, blockZ);
      if (!this.isWet(i)) {
         return ground;
      }

      int depth = top == null ? 64 : this.tile.water[i] - this.tile.ground[i];
      return this.colors.water(this.tile.wet[i], biome, blockX, blockZ, depth, ground);
   }

   private int floor() {
      int lowest = Integer.MAX_VALUE;

      for (int x = 0; x < 32; x++) {
         for (int z = 0; z < 32; z++) {
            int i = LandTile.index(x, z);
            int height = this.isHollow(i) ? this.below[i] : this.surface[i];
            lowest = Math.min(lowest, height == Integer.MIN_VALUE ? -2048 : height - 1);
         }
      }

      return lowest;
   }

   private void tops() {
      long[] same = new long[1024];

      for (int x = 0; x < 32; x++) {
         for (int z = 0; z < 32; z++) {
            int i = LandTile.index(x, z);
            if (this.surface[i] == Integer.MIN_VALUE) {
               same[x * 32 + z] = Long.MIN_VALUE;
            } else {
               boolean glows = glows(this.isBush(i) ? this.tile.leaves[i] : (this.isWet(i) ? this.tile.wet[i] : this.tile.top[i]));
               int dark = !this.isWet(i) && !glows && this.isCrown(i) ? IN_SHADE : 0;
               same[x * 32 + z] = (long)this.surface[i] << 32 | (long)dark << 18 | (long)this.topColor(x, z) << 2 | (this.low[i] ? 2 : 0) | (glows ? 1 : 0);
            }
         }
      }

      this.flat(same);
   }

   private void flat(long[] same) {
      this.flat(same, true);
   }

   private void flat(long[] same, boolean up) {
      for (int x = 0; x < 32; x++) {
         for (int z = 0; z < 32; z++) {
            long key = same[x * 32 + z];
            if (key != Long.MIN_VALUE) {
               int sizeZ = 1;

               while (z + sizeZ < 32 && same[x * 32 + z + sizeZ] == key) {
                  sizeZ++;
               }

               int sizeX = 1;

               while (x + sizeX < 32 && isAll(same, (x + sizeX) * 32 + z, sizeZ, key)) {
                  sizeX++;
               }

               for (int i = 0; i < sizeX; i++) {
                  Arrays.fill(same, (x + i) * 32 + z, (x + i) * 32 + z + sizeZ, Long.MIN_VALUE);
               }

               int y = (int)(key >> 32);
               if (!up) {
                  this.quads.add(5, LandQuads.ceiling(x, z, sizeX, sizeZ, y, (int)(key >> 2) & 65535, (int)(key >> 18) & 8191, (key & 1L) != 0L), y, y + 1);
               } else {
                  this.quads
                     .add(
                        2,
                        LandQuads.flat(x, z, sizeX, sizeZ, y, (int)(key >> 2) & 65535, (int)(key >> 18) & 8191, (key & 2L) != 0L, (key & 1L) != 0L),
                        y - 1,
                        y
                     );
               }
            }
         }
      }
   }

   static boolean isAll(long[] values, int from, int count, long value) {
      for (int i = 0; i < count; i++) {
         if (values[from + i] != value) {
            return false;
         }
      }

      return true;
   }

   private void walls(int direction, int towardsX, int towardsZ) {
      LandMesher.Run bush = new LandMesher.Run(direction, direction);
      LandMesher.Run crust = new LandMesher.Run(direction, direction);
      LandMesher.Run earth = new LandMesher.Run(direction, direction);
      LandMesher.Run rock = new LandMesher.Run(direction, direction);
      LandMesher.Run seam = new LandMesher.Run(direction, 6);
      int chunk = this.tile.level > 2 ? 0 : 16 >> this.tile.level;

      for (int line = 0; line < 32; line++) {
         for (int along = 0; along < 32; along++) {
            int x = towardsX == 0 ? along : line;
            int z = towardsX == 0 ? line : along;
            int here = LandTile.index(x, z);
            int next = LandTile.index(x + towardsX, z + towardsZ);
            boolean edge = line == (towardsX + towardsZ < 0 ? 0 : 31);
            this.wall(bush, crust, earth, rock, x, z, here, next, edge);
            if (chunk > 0 && line % chunk == (towardsX + towardsZ < 0 ? 0 : chunk - 1)) {
               if (along % chunk == 0) {
                  seam.end(this.quads);
               }

               this.seam(seam, x, z, here, next);
            }
         }

         seam.end(this.quads);
         bush.end(this.quads);
         crust.end(this.quads);
         earth.end(this.quads);
         rock.end(this.quads);
      }
   }

   static int skirt(int lower, int step) {
      return Math.max(Math.floorDiv(lower - 32 - 6 * step, 32) * 32, -2048);
   }

   private void wall(LandMesher.Run bush, LandMesher.Run crust, LandMesher.Run earth, LandMesher.Run rock, int x, int z, int here, int next, boolean edge) {
      int top = this.surface[here];
      if (top == Integer.MIN_VALUE) {
         bush.end(this.quads);
         crust.end(this.quads);
         earth.end(this.quads);
         rock.end(this.quads);
      } else {
         int bottom = this.surface[next] == Integer.MIN_VALUE ? top - 16 : this.surface[next];
         boolean wet = this.isWet(here);
         if (this.low[next] && (bottom < top || !this.low[here])) {
            bottom--;
         }

         boolean stands = this.tile.level == 0 && !edge && this.surface[next] != Integer.MIN_VALUE && !this.low[next];
         if (edge) {
            int beside = this.beside(next, top);
            bottom = beside == Integer.MIN_VALUE
               ? Math.min(bottom, top - 16)
               : skirt(Math.min(top, beside == this.surface[next] ? bottom : beside), this.tile.step);
         }

         if (edge && this.tile.isIceberg(here)) {
            bottom = Math.max(bottom, this.tile.sea - 8);
         }

         if (this.isHollow(here)) {
            bottom = Math.max(bottom, this.hollows.roof[here]);
         }

         int blockX = this.tile.blockX(x);
         int blockZ = this.tile.blockZ(z);
         if (this.isBush(here) && bottom < top) {
            BlockState leaves = this.tile.leaves[here];
            bush.add(
               this.quads,
               x,
               z,
               top,
               Math.max(bottom, this.ground[here]),
               this.colors.side(leaves, this.tile.biome[here], blockX, blockZ),
               false,
               stands && bottom >= this.ground[here],
               glows(leaves)
            );
            top = this.ground[here];
         } else {
            bush.end(this.quads);
         }

         if (bottom >= top) {
            crust.end(this.quads);
            earth.end(this.quads);
            rock.end(this.quads);
         } else {
            BlockState block = this.tile.top[here];
            int step = this.tile.step;
            if (!wet && block != null) {
               BlockState soil = step <= 2 ? under(block) : null;
               boolean gentle = step >= 4 && top - Math.max(bottom, this.ground[next]) <= step;
               int color = gentle
                  ? this.colors.top(block, this.tile.biome[here], blockX, blockZ)
                  : this.colors.side(block, this.tile.biome[here], blockX, blockZ);
               int middle = gentle ? bottom : Math.max(bottom, top - 4);
               int turf = soil == null ? middle : Math.max(middle, top - 1);
               crust.add(this.quads, x, z, top, turf, color, false, stands && turf == bottom, glows(block));
               if (turf <= middle) {
                  earth.end(this.quads);
               } else {
                  earth.add(
                     this.quads, x, z, turf, middle, this.colors.side(soil, this.tile.biome[here], blockX, blockZ), false, stands && middle == bottom, false
                  );
               }

               if (middle > bottom) {
                  BlockState deep = this.tile.deep[here];
                  rock.add(this.quads, x, z, middle, bottom, this.colors.side(deep, this.tile.biome[here], blockX, blockZ), false, stands, glows(deep));
               } else {
                  rock.end(this.quads);
               }
            } else {
               int bed = this.isHollow(here) && block != null ? Math.max(bottom, this.tile.ground[here] + 1) : bottom;
               boolean sunken = edge && wet && block != null && this.low[here] && this.low[next] && this.surface[next] == top;
               int color = sunken
                  ? this.colors.below(this.colors.top(block, this.tile.biome[here], blockX, blockZ), this.tile.water[here] - this.tile.ground[here])
                  : this.groundColor(x, z);
               crust.add(this.quads, x, z, top, bed, color, this.low[here], false, glows(this.tile.wet[here]));
               earth.end(this.quads);
               if (bed > bottom) {
                  BlockState deep = this.roofBlock(here);
                  rock.add(this.quads, x, z, bed, bottom, this.colors.side(deep, this.tile.biome[here], blockX, blockZ), false, false, glows(deep));
               } else {
                  rock.end(this.quads);
               }
            }
         }
      }
   }

   static @Nullable BlockState under(BlockState top) {
      return top.getBlock() instanceof SnowyDirtBlock ? Blocks.DIRT.defaultBlockState() : null;
   }

   private void seam(LandMesher.Run run, int x, int z, int here, int next) {
      int top = this.ground[here];
      BlockState block = this.tile.top[here];
      if (top != Integer.MIN_VALUE && block != null) {
         int blockX = this.tile.blockX(x);
         int blockZ = this.tile.blockZ(z);
         if (this.isWet(here)) {
            int depth = this.tile.water[here] - this.tile.ground[here];
            int color = this.colors.below(this.colors.top(block, this.tile.biome[here], blockX, blockZ), depth);
            run.add(this.quads, x, z, top, top - depth - 8, color, this.low[here], false, false);
         } else {
            int from = this.ground[next] == Integer.MIN_VALUE ? top : Math.min(top, this.ground[next]);
            BlockState deep = this.tile.deep[here];
            run.add(this.quads, x, z, from, from - 8, this.colors.side(deep, this.tile.biome[here], blockX, blockZ), false, false, glows(deep));
         }
      } else {
         run.end(this.quads);
      }
   }

   private void crowns() {
      long[] same = new long[1024];
      int[] heights = new int[1156];

      for (int i = 0; i < heights.length; i++) {
         heights[i] = this.isCrown(i) ? this.tile.crown[i] + 1 : Integer.MIN_VALUE;
      }

      boolean some = false;

      for (int x = 0; x < 32; x++) {
         for (int z = 0; z < 32; z++) {
            int i = LandTile.index(x, z);
            boolean crown = this.isCrown(i);
            some |= crown;
            same[x * 32 + z] = crown
               ? (long)heights[i] << 32 | (long)this.crownColor(x, z) << 2 | (glows(this.tile.leaves[i]) ? 1 : 0)
               : Long.MIN_VALUE;
         }
      }

      if (some) {
         this.flat(same);
         this.crownWalls(0, 0, -1);
         this.crownWalls(4, 0, 1);
         this.crownWalls(1, -1, 0);
         this.crownWalls(3, 1, 0);
      }
   }

   private void crownWalls(int direction, int towardsX, int towardsZ) {
      LandMesher.Run upper = new LandMesher.Run(direction, direction);
      LandMesher.Run lower = new LandMesher.Run(direction, direction);

      for (int line = 0; line < 32; line++) {
         for (int along = 0; along < 32; along++) {
            int x = towardsX == 0 ? along : line;
            int z = towardsX == 0 ? line : along;
            int here = LandTile.index(x, z);
            if (!this.isCrown(here)) {
               upper.end(this.quads);
               lower.end(this.quads);
            } else {
               int next = LandTile.index(x + towardsX, z + towardsZ);
               int blockX = this.tile.blockX(x);
               int blockZ = this.tile.blockZ(z);
               BlockState leaves = this.tile.leaves[here];
               BlockState stem = this.tile.trunk[here];
               int color = this.colors.side(leaves, this.tile.biome[here], blockX, blockZ);
               int top = this.tile.crown[here] + 1;
               int bottom = Math.max(this.tile.under[here], this.beside(next, top));
               boolean edge = line == (towardsX + towardsZ < 0 ? 0 : 31);
               boolean beside = !edge && this.isCrown(next) && this.tile.crown[next] + 1 > bottom && this.tile.under[next] < top;
               int above = beside ? Math.max(bottom, this.tile.crown[next] + 1) : bottom;
               int below = beside ? Math.min(top, this.tile.under[next]) : bottom;
               if (above < top) {
                  upper.add(this.quads, x, z, top, above, color, false, false, glows(leaves));
               } else {
                  upper.end(this.quads);
               }

               if (bottom < below) {
                  lower.add(this.quads, x, z, below, bottom, color, false, false, glows(leaves));
               } else {
                  lower.end(this.quads);
               }

               int root = Math.max(this.ground[here], this.surface[next]);
               if (stem != null && root < this.tile.under[here]) {
                  int under = this.tile.under[here];
                  this.quads
                     .add(
                        direction,
                        LandQuads.trunk(direction, x, z, under, root, this.colors.side(stem, this.tile.biome[here], blockX, blockZ), glows(stem)),
                        root,
                        under
                     );
               }
            }
         }

         upper.end(this.quads);
         lower.end(this.quads);
      }
   }

   private int belowColor(int x, int z) {
      int i = LandTile.index(x, z);
      int blockX = this.tile.blockX(x);
      int blockZ = this.tile.blockZ(z);
      BlockState top = this.hollows.top[i];
      int ground = top == null ? 0 : this.colors.top(top, this.tile.biome[i], blockX, blockZ);
      return this.hollows.isWet(i)
         ? this.colors
            .water(this.hollows.wet[i], this.tile.biome[i], blockX, blockZ, top == null ? 64 : this.hollows.water[i] - this.hollows.ground[i], ground)
         : ground;
   }

   private void hollowFlats() {
      long[] lands = new long[1024];
      long[] roofs = new long[1024];
      Arrays.fill(lands, Long.MIN_VALUE);
      Arrays.fill(roofs, Long.MIN_VALUE);

      for (int x = 0; x < 32; x++) {
         for (int z = 0; z < 32; z++) {
            int i = LandTile.index(x, z);
            if (this.isHollow(i)) {
               BlockState rock = this.roofBlock(i);
               int color = this.colors.side(rock, this.tile.biome[i], this.tile.blockX(x), this.tile.blockZ(z));
               roofs[x * 32 + z] = (long)this.hollows.roof[i] << 32 | 67108864L | (long)color << 2 | (glows(rock) ? 1 : 0);
               if (this.below[i] != Integer.MIN_VALUE) {
                  boolean low = this.isLowBelow(i);
                  boolean glows = glows(this.hollows.isWet(i) ? this.hollows.wet[i] : this.hollows.top[i]);
                  int dark = low || glows ? 0 : IN_SHADE;
                  lands[x * 32 + z] = (long)this.below[i] << 32 | (long)dark << 18 | (long)this.belowColor(x, z) << 2 | (low ? 2 : 0) | (glows ? 1 : 0);
               }
            }
         }
      }

      this.flat(lands);
      this.flat(roofs, false);
   }

   private BlockState roofBlock(int i) {
      BlockState deep = this.tile.deep[i] == null ? this.tile.top[i] : this.tile.deep[i];
      if (deep == null) {
         return Blocks.STONE.defaultBlockState();
      }

      BlockState soil = under(deep);
      return soil == null ? deep : soil;
   }

   private void hollowWalls(int direction, int towardsX, int towardsZ) {
      LandMesher.Run beside = new LandMesher.Run(direction, direction);
      LandMesher.Run upper = new LandMesher.Run(direction, direction);
      LandMesher.Run lower = new LandMesher.Run(direction, direction);

      for (int line = 0; line < 32; line++) {
         boolean edge = line == (towardsX + towardsZ < 0 ? 0 : 31);

         for (int along = 0; along < 32; along++) {
            int x = towardsX == 0 ? along : line;
            int z = towardsX == 0 ? line : along;
            int here = LandTile.index(x, z);
            int next = LandTile.index(x + towardsX, z + towardsZ);
            this.besideHollow(beside, x, z, here, next);
            if (this.isHollow(here) && this.below[here] != Integer.MIN_VALUE) {
               int top = this.below[here];
               int around = this.surface[next] == Integer.MIN_VALUE ? top - 16 : this.surface[next];
               if (edge) {
                  int land = this.beside(next, top);
                  this.belowWall(upper, x, z, here, top, land == Integer.MIN_VALUE ? top - 16 : skirt(Math.min(top, land), this.tile.step));
                  lower.end(this.quads);
               } else {
                  if (this.low[next] && (around < top || !this.isLowBelow(here))) {
                     around--;
                  }

                  this.belowWall(upper, x, z, here, top, around);
                  if (this.isHollow(next)) {
                     int land = this.below[next] == Integer.MIN_VALUE ? top - 16 : this.below[next];
                     if (this.below[next] != Integer.MIN_VALUE && this.isLowBelow(next) && (land < top || !this.isLowBelow(here))) {
                        land--;
                     }

                     this.belowWall(lower, x, z, here, Math.min(top, this.hollows.roof[next]), land);
                  } else {
                     lower.end(this.quads);
                  }
               }
            } else {
               upper.end(this.quads);
               lower.end(this.quads);
            }
         }

         beside.end(this.quads);
         upper.end(this.quads);
         lower.end(this.quads);
      }
   }

   private void besideHollow(LandMesher.Run run, int x, int z, int here, int next) {
      if (this.isHollow(next) && this.ground[here] != Integer.MIN_VALUE) {
         int top = Math.min(this.ground[here], this.hollows.roof[next]);
         int bottom = this.below[next] == Integer.MIN_VALUE ? top - 16 : this.below[next] - (this.isLowBelow(next) ? 1 : 0);
         bottom = this.isHollow(here) ? Math.max(bottom, this.hollows.roof[here]) : bottom;
         if ((!this.low[here] || !this.isLowBelow(next) || this.ground[here] != this.below[next]) && bottom < top) {
            boolean wet = this.isWet(here) && top == this.ground[here];
            BlockState rock = this.roofBlock(here);
            int color = wet ? this.groundColor(x, z) : this.colors.side(rock, this.tile.biome[here], this.tile.blockX(x), this.tile.blockZ(z));
            run.add(this.quads, x, z, top, bottom, color, wet && this.low[here], false, glows(wet ? this.tile.wet[here] : rock));
         } else {
            run.end(this.quads);
         }
      } else {
         run.end(this.quads);
      }
   }

   private void belowWall(LandMesher.Run run, int x, int z, int here, int top, int bottom) {
      if (bottom >= top) {
         run.end(this.quads);
      } else {
         boolean wet = this.hollows.isWet(here);
         BlockState block = wet ? this.hollows.wet[here] : this.hollows.top[here];
         BlockState soil = wet ? null : under(block);
         boolean flat = wet || this.tile.step >= 4 && top - bottom <= this.tile.step;
         int color = flat
            ? this.belowColor(x, z)
            : this.colors.side(soil == null ? block : soil, this.tile.biome[here], this.tile.blockX(x), this.tile.blockZ(z));
         run.add(this.quads, x, z, top, bottom, color, this.isLowBelow(here), false, glows(block));
      }
   }

   static final class Run {
      private final int direction;
      private final int group;
      private int x;
      private int z;
      private int length;
      private int top;
      private int bottom;
      private int color;
      private boolean water;
      private boolean stands;
      private boolean glows;
      private int shade;

      Run(int direction, int group) {
         this.direction = direction;
         this.group = group;
      }

      void add(LandQuads.Builder quads, int x, int z, int top, int bottom, int color, boolean water, boolean stands, boolean glows) {
         if (!this.goesOn(top, bottom, color, water, stands, 0, glows)) {
            this.start(quads, x, z, top, bottom, color, water, stands, 0, glows);
         }
      }

      int top() {
         return this.top;
      }

      boolean goesOn(int top, int bottom, int color, boolean water, boolean stands, int shade, boolean glows) {
         if (this.length != 0
            && this.top == top
            && this.bottom == bottom
            && this.color == color
            && this.water == water
            && this.stands == stands
            && this.shade == shade
            && this.glows == glows) {
            this.length++;
            return true;
         } else {
            return false;
         }
      }

      void start(LandQuads.Builder quads, int x, int z, int top, int bottom, int color, boolean water, boolean stands, int shade, boolean glows) {
         this.end(quads);
         this.x = x;
         this.z = z;
         this.length = 1;
         this.top = top;
         this.bottom = bottom;
         this.color = color;
         this.water = water;
         this.stands = stands;
         this.glows = glows;
         this.shade = shade;
      }

      void end(LandQuads.Builder quads) {
         if (this.length != 0) {
            for (int top = this.top; top > this.bottom; top -= 1023) {
               int bottom = Math.max(this.bottom, top - 1023);
               quads.add(
                  this.group,
                  LandQuads.wall(
                     this.direction,
                     this.x,
                     this.z,
                     this.length,
                     top,
                     bottom,
                     this.color,
                     this.water && top == this.top,
                     this.stands && bottom == this.bottom,
                     this.shade,
                     this.glows
                  ),
                  bottom,
                  top
               );
            }

            this.length = 0;
         }
      }
   }
}
