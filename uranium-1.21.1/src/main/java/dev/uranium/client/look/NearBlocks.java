package dev.uranium.client.look;

import com.mojang.blaze3d.platform.NativeImage;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.Arrays;
import net.minecraft.Util;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.chunk.DataLayer;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;

/**
 * The blocks around the camera, 256 x 128 x 256 of them, for the shader that looks for shadows. Every section has a row:
 * in one picture a bit for each block that throws a shadow and then one for each block of water, in the other the light from the sky.
 */
final class NearBlocks implements AutoCloseable {
   private static final int WIDE = 16;
   private static final int TALL = 8;
   private static final int SECTIONS = WIDE * WIDE * TALL;
   private static final int WORDS = 128;
   private static final long NANOS = 1_500_000L;
   private static final long MILLIS_BETWEEN = 4000L;
   private static final byte CLEAR = 1;
   private static final byte SOLID = 2;
   private static final byte WATER = 3;
   private final NativeImage blocks = new NativeImage(2 * WORDS, SECTIONS, true);
   private final NativeImage light = new NativeImage(4 * WORDS, SECTIONS, true);
   private final DynamicTexture blockTexture = new DynamicTexture(this.blocks);
   private final DynamicTexture lightTexture = new DynamicTexture(this.light);
   private final long[] places = new long[SECTIONS];
   private final long[] times = new long[SECTIONS];
   private final LongOpenHashSet changed = new LongOpenHashSet();
   private final byte[] kinds = new byte[Block.BLOCK_STATE_REGISTRY.size()];
   private final int[] solid = new int[WORDS];
   private final int[] water = new int[WORDS];
   final ClientLevel level;
   private int next;

   NearBlocks(ClientLevel level) {
      this.level = level;
      Arrays.fill(this.places, Long.MIN_VALUE);
   }

   int blockTexture() {
      return this.blockTexture.getId();
   }

   int lightTexture() {
      return this.lightTexture.getId();
   }

   void change(BlockPos pos) {
      this.changed.add(SectionPos.asLong(pos));
   }

   private static int slot(int x, int y, int z) {
      return x & WIDE - 1 | (z & WIDE - 1) << 4 | (y & TALL - 1) << 8;
   }

   void update(int centerX, int centerY, int centerZ) {
      LongIterator news = this.changed.iterator();

      while (news.hasNext()) {
         long place = news.nextLong();
         int slot = slot(SectionPos.x(place), SectionPos.y(place), SectionPos.z(place));
         if (this.places[slot] == place) {
            this.times[slot] = 0L;
            this.read(slot, place);
         }
      }

      this.changed.clear();
      long now = Util.getMillis();
      long end = Util.getNanos() + NANOS;

      for (int i = 0; i < SECTIONS && Util.getNanos() < end; i++) {
         int slot = this.next;
         this.next = (this.next + 1) % SECTIONS;
         int x = nearest(slot & WIDE - 1, centerX, WIDE);
         int z = nearest(slot >> 4 & WIDE - 1, centerZ, WIDE);
         int y = nearest(slot >> 8, centerY, TALL);
         long place = SectionPos.asLong(x, y, z);
         if (this.places[slot] != place || now - this.times[slot] > MILLIS_BETWEEN) {
            this.times[slot] = now;
            this.places[slot] = place;
            this.read(slot, place);
         }
      }
   }

   /** The place with this remainder that is closest to the camera. */
   static int nearest(int remainder, int center, int size) {
      int first = center - size / 2;
      return first + (remainder - first & size - 1);
   }

   private byte kind(BlockState block) {
      int id = Block.getId(block);
      byte kind = this.kinds[id];
      if (kind == 0) {
         boolean full = block.is(BlockTags.LEAVES)
            || block.isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO) && !block.propagatesSkylightDown(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
         // shortcut: fences, stairs and everything else that is not a whole block throws no shadow, smaller cells would be needed for them
         kind = full ? SOLID : (block.getFluidState().is(FluidTags.WATER) ? WATER : CLEAR);
         this.kinds[id] = kind;
      }

      return kind;
   }

   private void read(int slot, long place) {
      LevelChunk chunk = this.level.getChunkSource().getChunk(SectionPos.x(place), SectionPos.z(place), ChunkStatus.FULL, false);
      int index = this.level.getSectionIndexFromSectionY(SectionPos.y(place));
      LevelChunkSection section = chunk == null || index < 0 || index >= chunk.getSectionsCount() ? null : chunk.getSection(index);
      Arrays.fill(this.solid, 0);
      Arrays.fill(this.water, 0);
      if (section != null && !section.hasOnlyAir()) {
         if (!section.maybeHas(block -> this.kind(block) != SOLID)) {
            Arrays.fill(this.solid, -1);
         } else if (section.maybeHas(block -> this.kind(block) != CLEAR)) {
            for (int i = 0; i < 4096; i++) {
               byte kind = this.kind(section.getBlockState(i & 15, i >> 8, i >> 4 & 15));
               if (kind == SOLID) {
                  this.solid[i >> 5] |= 1 << i;
               } else if (kind == WATER) {
                  this.water[i >> 5] |= 1 << i;
               }
            }
         }
      }

      for (int i = 0; i < WORDS; i++) {
         this.blocks.setPixelRGBA(i, slot, this.solid[i]);
         this.blocks.setPixelRGBA(WORDS + i, slot, this.water[i]);
      }

      this.readLight(slot, SectionPos.of(place));
      upload(this.blockTexture, this.blocks, slot);
      upload(this.lightTexture, this.light, slot);
   }

   private void readLight(int slot, SectionPos place) {
      DataLayer layer = this.level.getLightEngine().getLayerListener(LightLayer.SKY).getDataLayerData(place);
      if (layer == null || layer.isEmpty()) {
         int all = this.level.getBrightness(LightLayer.SKY, place.center()) * 0x11111111;

         for (int i = 0; i < 4 * WORDS; i++) {
            this.light.setPixelRGBA(i, slot, all);
         }
      } else {
         // the game's own order is the one that the shader reads
         byte[] bytes = layer.getData();

         for (int i = 0; i < 4 * WORDS; i++) {
            this.light.setPixelRGBA(i, slot, bytes[4 * i] & 0xFF | (bytes[4 * i + 1] & 0xFF) << 8 | (bytes[4 * i + 2] & 0xFF) << 16 | bytes[4 * i + 3] << 24);
         }
      }
   }

   private static void upload(DynamicTexture texture, NativeImage image, int row) {
      texture.bind();
      image.upload(0, 0, row, 0, row, image.getWidth(), 1, false, false);
   }

   @Override
   public void close() {
      this.blockTexture.close();
      this.lightTexture.close();
   }
}