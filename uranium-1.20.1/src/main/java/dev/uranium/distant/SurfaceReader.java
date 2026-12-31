package dev.uranium.distant;

import net.minecraft.core.QuartPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import org.jetbrains.annotations.Nullable;

final class SurfaceReader {
   private static final int LEAST = 4;
   private final ChunkAccess chunk;
   private final int sea;
   private final byte[] full;
   private @Nullable BlockState rock;
   private final Surface out = new Surface(16);

   private SurfaceReader(ChunkAccess chunk, int sea) {
      this.chunk = chunk;
      this.sea = sea;
      this.full = new byte[chunk.getSectionsCount()];
   }

   static Surface read(ChunkAccess chunk, int sea) {
      SurfaceReader reader = new SurfaceReader(chunk, sea);

      for (int x = 0; x < 16; x++) {
         for (int z = 0; z < 16; z++) {
            reader.column(x, z);
         }
      }

      return reader.out;
   }

   private void column(int x, int z) {
      Surface out = this.out;
      int i = out.index(x, z);
      int bottom = this.chunk.getMinBuildHeight();
      int highest = this.chunk.getHeight(Types.WORLD_SURFACE, x, z);
      boolean snow = false;
      boolean snowyCrown = false;

      for (int y = highest; y >= bottom; y--) {
         LevelChunkSection section = this.chunk.getSection(this.chunk.getSectionIndex(y));
         if (section.hasOnlyAir()) {
            y &= -16;
         } else {
            BlockState block = section.getBlockState(x, y & 15, z);
            if (!block.isAir()) {
               if (isPlant(block)) {
                  if (out.water[i] == -32768 && this.plant(i, y, block)) {
                     snowyCrown = snow;
                     snow = false;
                  }
               } else if (block.is(Blocks.SNOW)) {
                  snow = true;
               } else if (block.is(Blocks.ICE) || block.is(Blocks.FROSTED_ICE) || !block.getFluidState().isEmpty() && !isGround(block)) {
                  if (out.water[i] == -32768) {
                     out.water[i] = (short)y;
                     out.wet[i] = !(block.getBlock() instanceof LiquidBlock) && !block.getFluidState().isEmpty()
                        ? block.getFluidState().createLegacyBlock()
                        : block;
                  }
               } else if (isGround(block)) {
                  out.ground[i] = (short)y;
                  out.top[i] = block;
                  out.deep[i] = this.below(x, y - 5, z, block);
                  break;
               }
            }
         }
      }

      int surface = Math.max(out.ground[i], out.water[i]);
      if (out.ground[i] > this.sea + 4) {
         this.hollow(i, x, z);
      }

      out.biome[i] = this.chunk.getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(Math.max(surface, bottom)), QuartPos.fromBlock(z));
      out.flags[i] = (byte)(1 | (snow ? 2 : 0) | (snowyCrown ? 4 : 0));
   }

   private void hollow(int i, int x, int z) {
      int bottom = this.chunk.getMinBuildHeight();
      int most = 3;
      int air = -32768;
      int water = -32768;
      BlockState wet = null;
      LevelChunkSection section = null;
      boolean hasAir = false;

      for (int y = this.out.ground[i] - 1; y >= bottom; y--) {
         if (section == null || (y & 15) == 15) {
            int index = this.chunk.getSectionIndex(y);
            section = this.chunk.getSection(index);
            if (this.full[index] == 0) {
               this.full[index] = (byte)(!section.hasOnlyAir() && !section.getStates().maybeHas(blockx -> !isGround(blockx)) ? 1 : 2);
            }

            hasAir = this.full[index] == 2;
         }

         if (air == -32768) {
            if (y < this.sea) {
               return;
            }

            if (!hasAir) {
               y &= -16;
               continue;
            }
         } else if (section.hasOnlyAir()) {
            y &= -16;
            continue;
         }

         BlockState block = section.getBlockState(x, y & 15, z);
         boolean solid = block == this.rock || isGround(block) && !isPlant(block) && !block.is(Blocks.ICE) && !block.is(Blocks.FROSTED_ICE);
         this.rock = solid ? block : this.rock;
         boolean fluid = !solid && (block.is(Blocks.ICE) || block.is(Blocks.FROSTED_ICE) || !block.getFluidState().isEmpty());
         if (air == -32768) {
            air = !solid && !fluid ? y : -32768;
         } else {
            if (fluid && water == -32768) {
               water = y;
               wet = !(block.getBlock() instanceof LiquidBlock) && !block.getFluidState().isEmpty() ? block.getFluidState().createLegacyBlock() : block;
            }

            if (solid) {
               int height = air - Math.max(Math.max(y, water), this.sea - 1);
               if (height > most) {
                  most = height;
                  this.add(i, air + 1, y, block, water, wet);
               }

               air = -32768;
               water = -32768;
               wet = null;
            }
         }
      }

      if (air != -32768) {
         this.add(i, air + 1, -32768, null, water, wet);
      }
   }

   private void add(int i, int roof, int ground, @Nullable BlockState top, int water, @Nullable BlockState wet) {
      Hollows hollows = this.out.hollows();
      hollows.roof[i] = (short)roof;
      hollows.ground[i] = (short)ground;
      hollows.top[i] = top;
      hollows.water[i] = (short)water;
      hollows.wet[i] = wet;
   }

   private boolean plant(int i, int y, BlockState block) {
      Surface out = this.out;
      boolean log = block.is(BlockTags.LOGS);
      if (out.cover[i] == 0.0F) {
         out.cover[i] = 1.0F;
         out.crown[i] = (short)y;
         out.under[i] = (short)y;
         out.leaves[i] = block;
         return true;
      }

      if (y == out.under[i] - 1 && out.trunk[i] == null) {
         if (log == out.leaves[i].is(BlockTags.LOGS)) {
            out.under[i] = (short)y;
         } else {
            out.trunk[i] = block;
         }
      }

      return false;
   }

   private BlockState below(int x, int y, int z, BlockState top) {
      if (y < this.chunk.getMinBuildHeight()) {
         return top;
      }

      BlockState block = this.chunk.getSection(this.chunk.getSectionIndex(y)).getBlockState(x, y & 15, z);
      return isGround(block) ? block : top;
   }

   private static boolean isPlant(BlockState block) {
      return block.is(BlockTags.LEAVES)
         || block.is(BlockTags.LOGS)
         || block.is(Blocks.RED_MUSHROOM_BLOCK)
         || block.is(Blocks.BROWN_MUSHROOM_BLOCK)
         || block.is(Blocks.MUSHROOM_STEM);
   }

   private static boolean isGround(BlockState block) {
      return Types.OCEAN_FLOOR.isOpaque().test(block);
   }
}
