package dev.uranium.client.distant;

import com.mojang.blaze3d.platform.NativeImage;
import dev.uranium.client.ScreenPass;
import dev.uranium.client.ShaderPack;
import dev.uranium.distant.LandView;
import net.minecraft.Util;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;

/** Which sections the game draws itself, one bit for each. The shader leaves a hole there. */
public final class RealChunks implements AutoCloseable {
   private static final int SIZE = 128;
   private static final int WHOLE = -1;
   private static final int PER_FRAME = 96;
   /** Milliseconds. Every block down to the bottom of the sea takes a while, and hardly ever changes. */
   private static final long REMEMBERED = 4096L;
   private Vec3 lastCamera = Vec3.ZERO;
   private static final long FOR_GROUND = 1000L;
   private final long[] waiting = new long[SIZE * SIZE];
   private final long[] lookedAt = new long[SIZE * SIZE];
   /** The lowest ground of a chunk that can be seen from above, times two, and one more if any of it is below water. */
   private final int[] grounds = new int[SIZE * SIZE];
   /** Sodium draws a circle of chunks, the game itself a square. */
   private static final boolean ROUND = ModList.get().isLoaded("sodium");
   private final int[] built = new int[SIZE * SIZE];
   private final NativeImage picture = new NativeImage(SIZE, SIZE, true);
   private final DynamicTexture texture = new DynamicTexture(this.picture);
   private final MutableBlockPos pos = new MutableBlockPos();
   private int centerX;
   private int centerZ;
   private int radius = -1;
   private int lowest;
   private int highest;
   private int next;
   private boolean changed = true;
   private long checkedAt;

   private static int index(int x, int z) {
      return (z & SIZE - 1) * SIZE + (x & SIZE - 1);
   }

   int texture() {
      return this.texture.getId();
   }

   int reach() {
      return this.radius;
   }

   void update(ClientLevel level, LevelRenderer renderer, Vec3 camera, int distance) {
      int centerX = SectionPos.blockToSectionCoord(camera.x);
      int centerY = SectionPos.blockToSectionCoord(camera.y);
      int centerZ = SectionPos.blockToSectionCoord(camera.z);
      // the game itself draws nothing that is further below than it draws to the sides
      this.lowest = ScreenPass.VULKAN ? Integer.MIN_VALUE : centerY - distance;
      this.highest = ScreenPass.VULKAN ? Integer.MAX_VALUE : centerY + distance;
      int radius = Math.min(distance, SIZE / 2 - 2);
      if (centerX != this.centerX || centerZ != this.centerZ || radius != this.radius) {
         this.centerX = centerX;
         this.centerZ = centerZ;
         this.radius = radius;

         for (int z = -SIZE / 2; z < SIZE / 2; z++) {
            for (int x = -SIZE / 2; x < SIZE / 2; x++) {
               if (Math.max(Math.abs(x), Math.abs(z)) > radius) {
                  this.set(index(centerX + x, centerZ + z), 0);
               }
            }
         }
      }

      long now = Util.getMillis();
      if (now - this.checkedAt < 16L) {
         return;
      }

      this.checkedAt = now;
      int side = 2 * radius + 1;
      // how far the camera gets until every chunk was looked at again. Less than that and there would be gaps, more and the outermost water is there twice
      double margin = Mth.clamp(camera.distanceTo(this.lastCamera) * (side * side / PER_FRAME + 1), 0.01, 1.0);
      this.lastCamera = camera;

      for (int i = 0; i < Math.min(PER_FRAME, side * side); i++) {
         this.next = (this.next + 1) % (side * side);
         int x = centerX - radius + this.next % side;
         int z = centerZ - radius + this.next / side;
         this.set(index(x, z), ROUND && !isWithin(camera.x, camera.z, x, z, distance * 16 - margin) ? 0 : this.sections(level, renderer, x, z));
      }

      if (this.changed) {
         this.changed = false;
         this.texture.upload();
      }
   }

   /** Whether any of the chunk is so near. A little less, because not every chunk is looked at in every frame. */
   public static boolean isWithin(double cameraX, double cameraZ, int x, int z, int distance) {
      return isWithin(cameraX, cameraZ, x, z, distance * 16 - 1.0);
   }

   private static boolean isWithin(double cameraX, double cameraZ, int x, int z, double most) {
      // like Sodium 0.8, which adds a block on every side for models that stick out
      double awayX = cameraX - Mth.clamp(cameraX, (x << 4) - 1, (x << 4) + 17);
      double awayZ = cameraZ - Mth.clamp(cameraZ, (z << 4) - 1, (z << 4) + 17);
      return awayX * awayX + awayZ * awayZ < most * most;
   }

   private void set(int index, int sections) {
      if (this.built[index] != sections) {
         this.built[index] = sections;
         this.picture.setPixelRGBA(index & SIZE - 1, index / SIZE, sections);
         this.changed = true;
      }
   }

   // shortcut: 32 sections, so land in worlds more than 512 blocks tall is only hidden up to there. Use two pixels once somebody plays one
   private int sections(ClientLevel level, LevelRenderer renderer, int x, int z) {
      LevelChunk chunk = level.getChunkSource().getChunk(x, z, ChunkStatus.FULL, false);
      if (chunk == null) {
         return 0;
      }

      int at = index(x, z);
      long look = ChunkPos.asLong(x, z) * 31L + Util.getMillis() / REMEMBERED;
      if (this.lookedAt[at] != look) {
         this.lookedAt[at] = look;
         this.grounds[at] = this.ground(level, chunk);
      }

      boolean wet = (this.grounds[at] & 1) != 0;
      int surface = SectionPos.blockToSectionCoord(this.grounds[at] >> 1) - level.getMinSection();
      int count = Math.min(32, chunk.getSectionsCount());
      int bits = 0;
      boolean whole = true;
      boolean some = false;

      for (int section = 0; section < count; section++) {
         boolean air = chunk.getSection(section).hasOnlyAir();
         boolean compiled = !air
            && section + level.getMinSection() >= this.lowest
            && section + level.getMinSection() <= this.highest
            && renderer.isSectionCompiled(this.pos.set(x << 4, SectionPos.sectionToBlockCoord(section + level.getMinSection()), z << 4));
         bits |= air || compiled ? 1 << section : 0;
         some |= compiled;
         whole &= air || compiled || section < surface;
      }

      if (wet && some && !whole) {
         // Sodium never makes ground it thinks nobody can see, like the bottom of a trench, and has made the rest by then
         long now = Util.getMillis();
         this.waiting[at] = this.waiting[at] == 0L ? now : this.waiting[at];
         whole = now - this.waiting[at] > FOR_GROUND;
      } else {
         this.waiting[at] = 0L;
      }

      // distant water hides the ground below it, so there is nothing to show while only the ground is missing.
      // With a pack, that ground is seen through the real water, and water on top of water would be too bright
      return !some || wet && !whole && !ShaderPack.isOn() ? 0 : (whole ? WHOLE : bits);
   }

   private int ground(ClientLevel level, LevelChunk chunk) {
      int lowest = Integer.MAX_VALUE;
      int wet = 0;

      for (int i = 0; i < 256; i += 5) {
         int height = chunk.getHeight(Types.WORLD_SURFACE, i & 15, i >> 4);
         this.pos.set(i & 15, height, i >> 4);

         // one by one: there are caves full of water below thin ground, and the game never draws those
         while (height > level.getMinBuildHeight() && !chunk.getFluidState(this.pos.setY(height)).isEmpty()) {
            wet = 1;
            height--;
         }

         lowest = Math.min(lowest, height);
      }

      return lowest * 2 | wet;
   }

   /** Whether chunks that the game should have by now are not there yet. The outermost ones never come in some directions. */
   boolean isWaiting(ClientLevel level, Vec3 camera) {
      for (int z = this.centerZ - this.radius; z <= this.centerZ + this.radius; z++) {
         for (int x = this.centerX - this.radius; x <= this.centerX + this.radius; x++) {
            if (isWithin(camera.x, camera.z, x, z, this.radius - 1) && !level.getChunkSource().hasChunk(x, z)) {
               return true;
            }
         }
      }

      return false;
   }

   /** Whether nothing of the tile can be seen. */
   boolean covers(long key) {
      int size = 2 << LandView.level(key);
      int fromX = LandView.tileX(key) * size;
      int fromZ = LandView.tileZ(key) * size;
      if (fromX < this.centerX - this.radius
         || fromZ < this.centerZ - this.radius
         || fromX + size > this.centerX + this.radius + 1
         || fromZ + size > this.centerZ + this.radius + 1) {
         return false;
      }

      for (int z = fromZ; z < fromZ + size; z++) {
         for (int x = fromX; x < fromX + size; x++) {
            if (this.built[index(x, z)] != WHOLE) {
               return false;
            }
         }
      }

      return true;
   }

   /** Whether any of the tile is where real chunks are. */
   boolean touches(long key) {
      int size = 2 << LandView.level(key);
      int fromX = LandView.tileX(key) * size;
      int fromZ = LandView.tileZ(key) * size;

      for (int z = Math.max(fromZ, this.centerZ - this.radius); z < Math.min(fromZ + size, this.centerZ + this.radius + 1); z++) {
         for (int x = Math.max(fromX, this.centerX - this.radius); x < Math.min(fromX + size, this.centerX + this.radius + 1); x++) {
            if (this.built[index(x, z)] != 0) {
               return true;
            }
         }
      }

      return false;
   }

   boolean isAroundCamera() {
      for (int i = 0; i < 9; i++) {
         if (this.built[index(this.centerX + i % 3 - 1, this.centerZ + i / 3 - 1)] != WHOLE) {
            return false;
         }
      }

      return true;
   }

   @Override
   public void close() {
      this.texture.close();
   }
}