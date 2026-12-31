package dev.uranium.world;

import java.util.function.BiFunction;
import net.minecraft.core.SectionPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.util.Mth;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.CollisionGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class BlockSearch<T> {
   private static final double EPSILON = 1.0E-7;
   private static final BlockState AIR = Blocks.AIR.defaultBlockState();
   private final CollisionGetter level;
   private final CollisionContext context;
   private final AABB box;
   private final boolean onlySuffocatingBlocks;
   private final BiFunction<MutableBlockPos, VoxelShape, T> result;
   private final MutableBlockPos pos;
   private final int x0;
   private final int y0;
   private final int z0;
   private final int x1;
   private final int y1;
   private final int z1;
   private final boolean border;
   private int x;
   private int y;
   private int z;
   private BlockGetter chunk;
   private LevelChunkSection[] sections;
   private int chunkX;
   private int chunkZ;
   private int minSectionY;
   private VoxelShape boxShape;

   public BlockSearch(
      CollisionGetter level,
      CollisionContext context,
      AABB box,
      boolean onlySuffocatingBlocks,
      MutableBlockPos pos,
      BiFunction<MutableBlockPos, VoxelShape, T> result
   ) {
      this.level = level;
      this.context = context;
      this.box = box;
      this.onlySuffocatingBlocks = onlySuffocatingBlocks;
      this.pos = pos;
      this.result = result;
      int x0 = Mth.floor(box.minX - 1.0E-7) - 1;
      int x1 = Mth.floor(box.maxX + 1.0E-7) + 1;
      int y0 = Mth.floor(box.minY - 1.0E-7) - 1;
      int y1 = Mth.floor(box.maxY + 1.0E-7) + 1;
      int z0 = Mth.floor(box.minZ - 1.0E-7) - 1;
      int z1 = Mth.floor(box.maxZ + 1.0E-7) + 1;
      this.border = this.anythingReachesOut(x0, y0, z0, x1, y1, z1);
      int less = this.border ? 0 : 1;
      this.x0 = this.x = x0 + less;
      this.y0 = this.y = y0 + less;
      this.z0 = this.z = z0 + less;
      this.x1 = x1 - less;
      this.y1 = y1 - less;
      this.z1 = z1 - less;
   }

   public T next() {
      int x = this.x;
      int y = this.y;
      int z = this.z;
      T found = null;

      label25:
      while (z <= this.z1) {
         while (y <= this.y1) {
            while (x <= this.x1) {
               found = this.check(x++, y, z);
               if (found != null) {
                  break label25;
               }
            }

            x = this.x0;
            y++;
         }

         y = this.y0;
         z++;
      }

      this.x = x;
      this.y = y;
      this.z = z;
      return found;
   }

   private boolean anythingReachesOut(int x0, int y0, int z0, int x1, int y1, int z1) {
      int chunkX1 = SectionPos.blockToSectionCoord(x1);
      int chunkZ1 = SectionPos.blockToSectionCoord(z1);

      for (int chunkZ = SectionPos.blockToSectionCoord(z0); chunkZ <= chunkZ1; chunkZ++) {
         for (int chunkX = SectionPos.blockToSectionCoord(x0); chunkX <= chunkX1; chunkX++) {
            if (this.enter(chunkX, chunkZ)) {
               LevelChunkSection[] sections = this.sections;
               if (sections == null) {
                  return true;
               }

               int to = Math.min(sections.length - 1, SectionPos.blockToSectionCoord(y1) - this.minSectionY);

               for (int i = Math.max(0, SectionPos.blockToSectionCoord(y0) - this.minSectionY); i <= to; i++) {
                  if (!sections[i].hasOnlyAir() && LargeShapes.mayReachOut(sections[i])) {
                     return true;
                  }
               }
            }
         }
      }

      return false;
   }

   private boolean enter(int chunkX, int chunkZ) {
      if (this.chunk == null || chunkX != this.chunkX || chunkZ != this.chunkZ) {
         BlockGetter chunk = this.level.getChunkForCollisions(chunkX, chunkZ);
         this.chunk = chunk;
         this.chunkX = chunkX;
         this.chunkZ = chunkZ;
         this.sections = null;
         if (chunk != null && (chunk.getClass() == LevelChunk.class || chunk.getClass() == ProtoChunk.class)) {
            this.sections = ((ChunkAccess)chunk).getSections();
            this.minSectionY = ((ChunkAccess)chunk).getMinSection();
         }
      }

      return this.chunk != null;
   }

   private T check(int x, int y, int z) {
      int sides = 0;
      if (this.border) {
         sides = (x != this.x0 && x != this.x1 ? 0 : 1) + (y != this.y0 && y != this.y1 ? 0 : 1) + (z != this.z0 && z != this.z1 ? 0 : 1);
         if (sides == 3) {
            return null;
         }
      }

      if (!this.enter(SectionPos.blockToSectionCoord(x), SectionPos.blockToSectionCoord(z))) {
         return null;
      }

      BlockState state;
      if (this.sections != null) {
         int index = SectionPos.blockToSectionCoord(y) - this.minSectionY;
         if (index < 0 || index >= this.sections.length || this.sections[index].hasOnlyAir()) {
            return null;
         }

         state = this.sections[index].getBlockState(x & 15, y & 15, z & 15);
         if (state == AIR) {
            return null;
         }

         this.pos.set(x, y, z);
      } else {
         state = this.chunk.getBlockState(this.pos.set(x, y, z));
      }

      if ((sides != 1 || state.hasLargeCollisionShape())
         && (sides != 2 || state.is(Blocks.MOVING_PISTON))
         && (!this.onlySuffocatingBlocks || state.isSuffocating(this.chunk, this.pos))) {
         VoxelShape shape = state.getCollisionShape(this.level, this.pos, this.context);
         if (shape == Shapes.block()) {
            return this.box.intersects(x, y, z, x + 1.0, y + 1.0, z + 1.0) ? this.result.apply(this.pos, shape.move(x, y, z)) : null;
         } else if (!shape.isEmpty() && this.mayTouch(shape, x, y, z)) {
            VoxelShape moved = shape.move(x, y, z);
            return Shapes.joinIsNotEmpty(moved, this.boxShape, BooleanOp.AND) ? this.result.apply(this.pos, moved) : null;
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   private boolean mayTouch(VoxelShape shape, int x, int y, int z) {
      if (this.boxShape == null) {
         this.boxShape = Shapes.create(this.box);
      }

      return !this.boxShape.isEmpty() && this.mayTouch(shape, Axis.X, x) && this.mayTouch(shape, Axis.Y, y) && this.mayTouch(shape, Axis.Z, z);
   }

   private boolean mayTouch(VoxelShape shape, Axis axis, double offset) {
      return !(shape.max(axis) + offset < this.boxShape.min(axis) - 1.0E-7) && !(this.boxShape.max(axis) < shape.min(axis) + offset - 1.0E-7);
   }
}
