package dev.uranium.world;

import java.util.Arrays;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.util.BitStorage;
import net.minecraft.util.SimpleBitStorage;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.PalettedContainer;
import net.minecraft.world.level.chunk.PalettedContainer.Data;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class SkySources {
   private static final byte OPEN = 0;
   private static final byte CLOSED = 1;
   private static final byte SHAPED = 2;

   private SkySources() {
   }

   private static byte kind(BlockState state) {
      return (byte)(state.getLightBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO) != 0 ? 1 : (state.canOcclude() && state.useShapeForLightOcclusion() ? 2 : 0));
   }

   private static boolean meets(BlockState above, BlockState below, byte kind) {
      VoxelShape upper = above == null ? Shapes.empty() : above.getFaceOcclusionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO, Direction.DOWN);
      VoxelShape lower = kind == 2 ? below.getFaceOcclusionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO, Direction.UP) : Shapes.empty();
      return Shapes.faceShapeOccludes(upper, lower);
   }

   /** Shapes of these blocks depend on where they are, so the shared answer for a block state does not hold. */
   public static boolean canFill(LevelChunkSection[] sections) {
      for (LevelChunkSection section : sections) {
         if (!section.hasOnlyAir() && section.maybeHas(state -> state.getBlock().hasDynamicShape())) {
            return false;
         }
      }

      return true;
   }

   public static void fill(LevelChunkSection[] sections, int minSectionY, int lowest, BitStorage heights) {
      SkySources.Columns columns = new SkySources.Columns(lowest, heights);
      int index = sections.length;

      while (--index >= 0 && columns.left > 0) {
         if (sections[index].hasOnlyAir()) {
            columns.forgetAbove();
         } else {
            columns.follow(sections[index].getStates(), SectionPos.sectionToBlockCoord(minSectionY + index));
         }
      }

      columns.reachBottom();
   }

   private static final class Columns {
      private final int lowest;
      private final BitStorage heights;
      private final int[] open = new int[16];
      private int left = 256;
      private final BlockState[] above = new BlockState[256];
      private boolean anyAbove;

      private Columns(int lowest, BitStorage heights) {
         this.lowest = lowest;
         this.heights = heights;
         Arrays.fill(this.open, 65535);
      }

      private void forgetAbove() {
         if (this.anyAbove) {
            Arrays.fill(this.above, null);
            this.anyAbove = false;
         }
      }

      private void close(int column, int y) {
         this.open[column >> 4] = this.open[column >> 4] & ~(1 << (column & 15));
         this.left--;
         this.heights.set(column, Math.max(y, this.lowest) - this.lowest);
      }

      private void reachBottom() {
         for (int z = 0; z < 16; z++) {
            for (int row = this.open[z]; row != 0; row &= row - 1) {
               this.heights.set(z << 4 | Integer.numberOfTrailingZeros(row), 0);
            }
         }
      }

      private void follow(PalettedContainer<BlockState> states, int bottom) {
         Data<BlockState> data = states.data;
         BitStorage storage = data.storage();
         int known = storage.getBits() <= 8 ? data.palette().getSize() : 0;
         byte[] kinds = new byte[known];
         BlockState[] palette = new BlockState[known];
         long[] rows = storage.getBits() == 4 && storage instanceof SimpleBitStorage ? storage.getRaw() : null;
         int firstOpen = -1;

         for (int i = 0; i < known; i++) {
            palette[i] = data.palette().valueFor(i);
            kinds[i] = SkySources.kind(palette[i]);
            firstOpen = firstOpen < 0 && kinds[i] == 0 ? i : firstOpen;
         }

         long openRow = firstOpen * 1229782938247303441L;
         rows = firstOpen < 0 ? null : rows;

         for (int y = 15; y >= 0 && this.left > 0; y--) {
            for (int z = 0; z < 16; z++) {
               int row = this.open[z];
               if (row != 0) {
                  int start = y << 8 | z << 4;
                  if (rows == null || this.anyAbove || rows[start >> 4] != openRow) {
                     for (; row != 0; row &= row - 1) {
                        int x = Integer.numberOfTrailingZeros(row);
                        int column = z << 4 | x;
                        int id = storage.get(start | x);
                        BlockState state = known > 0 ? palette[id] : data.palette().valueFor(id);
                        byte kind = known > 0 ? kinds[id] : SkySources.kind(state);
                        BlockState above = this.above[column];
                        if (kind != 1 && (kind != 2 && above == null || !SkySources.meets(above, state, kind))) {
                           if (kind == 2) {
                              this.above[column] = state;
                              this.anyAbove = true;
                           } else if (above != null) {
                              this.above[column] = null;
                           }
                        } else {
                           this.close(column, bottom + y + 1);
                        }
                     }
                  }
               }
            }
         }
      }
   }
}
