package dev.uranium.client.distant;

import com.mojang.blaze3d.platform.NativeImage;
import dev.uranium.Uranium;
import dev.uranium.distant.BiomeBlend;
import dev.uranium.distant.LandColors;
import dev.uranium.distant.LandTile;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.WeightedBakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSpecialEffects.GrassColorModifier;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HugeMushroomBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.material.FluidState;
import org.jetbrains.annotations.Nullable;

/** The textures of each block, seen from above and from the side, and the average of them for further away. */
final class BlockPalette {
   private static final float[] WATER_LIGHT = new float[16];
   private final Map<BlockState, Paint[]> blocks = new ConcurrentHashMap<>();
   private final LandPaints paints;

   BlockPalette(LandPaints paints) {
      this.paints = paints;
   }

   private Paint paint(BlockState state, boolean side) {
      return this.blocks.computeIfAbsent(state, BlockPalette::read)[side ? 1 : 0];
   }

   private static Paint[] read(BlockState state) {
      if (state.getBlock() instanceof HugeMushroomBlock) {
         // sides towards other mushroom blocks look like its inside, and land never shows those
         state = state.getBlock().defaultBlockState();
      }

      try {
         BakedModel model = Minecraft.getInstance().getBlockRenderer().getBlockModel(state);
         if (!state.getFluidState().isEmpty()) {
            Paint paint = new Paint();
            paint.opaque = 0.0F;
            paint.add(model.getParticleIcon(), 0);
            return new Paint[]{paint, paint};
         }

         return new Paint[]{read(state, model, Direction.UP), read(state, model, Direction.NORTH)};
      } catch (RuntimeException | LinkageError e) {
         Uranium.LOGGER.warn("Could not read the model of {}. Distant land gives it the color it has on maps", state, e);
         int color = state.getMapColor(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).col;
         Paint paint = new Paint();
         paint.plain[0] = color >> 16 & 0xFF;
         paint.plain[1] = color >> 8 & 0xFF;
         paint.plain[2] = color & 0xFF;
         return new Paint[]{paint, paint};
      }
   }

   private static Paint read(BlockState state, BakedModel model, Direction side) {
      RandomSource random = RandomSource.create(42L);
      List<BakedQuad> quads = new ArrayList<>(model.getQuads(state, side, random));
      random.setSeed(42L);
      model.getQuads(state, null, random).stream().filter(quad -> quad.getDirection() == side).forEach(quads::add);
      Paint paint = new Paint();
      float holes = 1.0F;

      for (BakedQuad quad : quads) {
         holes *= 1.0F - paint.add(quad.getSprite(), quad.getTintIndex());
      }

      boolean clear = ItemBlockRenderTypes.getChunkRenderType(state) == RenderType.translucent();
      paint.leaves = state.is(BlockTags.LEAVES);
      paint.turns = side == Direction.UP && model instanceof WeightedBakedModel;
      if (!clear && !quads.isEmpty() && quads.size() <= 2 && quads.stream().allMatch(BlockPalette::isWhole)) {
         quads.forEach(quad -> paint.layers.add(layer(quad)));
      }

      if (quads.isEmpty()) {
         paint.add(model.getParticleIcon(), -1);
      } else if (!clear) {
         // through the holes in leaves you see others in the shade
         for (int i = 0; i < 3; i++) {
            paint.plain[i] *= 1.0F - holes * 0.6F;
            paint.tinted[i] *= 1.0F - holes * 0.6F;
         }
      }

      return paint;
   }

   /** Whether the quad shows all of its texture. Others would need to know which part of the side they cover. */
   private static boolean isWhole(BakedQuad quad) {
      TextureAtlasSprite sprite = quad.getSprite();
      int[] corners = quad.getVertices();
      int size = corners.length / 4;
      float[] part = new float[]{1.0F, 1.0F, 0.0F, 0.0F};

      for (int i = 0; i < 4; i++) {
         float u = (Float.intBitsToFloat(corners[i * size + 4]) - sprite.getU0()) / (sprite.getU1() - sprite.getU0());
         float v = (Float.intBitsToFloat(corners[i * size + 5]) - sprite.getV0()) / (sprite.getV1() - sprite.getV0());
         part = new float[]{Math.min(part[0], u), Math.min(part[1], v), Math.max(part[2], u), Math.max(part[3], v)};
      }

      return part[2] - part[0] > 0.9F && part[3] - part[1] > 0.9F;
   }

   private static LandPaints.Layer layer(BakedQuad quad) {
      TextureAtlasSprite sprite = quad.getSprite();
      return new LandPaints.Layer(sprite.getX(), sprite.getY(), sprite.contents().width(), sprite.contents().height(), quad.getTintIndex() >= 0);
   }

   LandColors forOneThread() {
      return new Painter();
   }

   private static float light(int depth) {
      return WATER_LIGHT[Mth.clamp(depth, 0, 15)];
   }

   static {
      for (int depth = 0; depth < WATER_LIGHT.length; depth++) {
         float level = Math.max(0, 15 - depth) / 15.0F;
         float light = Math.min(1.0F, 0.039215688F + level / (4.0F - 3.0F * level));
         float dark = 1.0F - light;
         WATER_LIGHT[depth] = (light + 1.0F - dark * dark * dark * dark) / 2.0F;
      }
   }

   private static final class Paint {
      final float[] plain = new float[3];
      final float[] tinted = new float[3];
      float opaque = 1.0F;
      final List<LandPaints.Layer> layers = new ArrayList<>();
      boolean leaves;
      boolean turns;
      int tint = -1;
      private boolean first = true;

      float add(TextureAtlasSprite sprite, int tintIndex) {
         float[] color = new float[3];
         float covers = average(sprite.contents(), color);
         float over = this.first || this.opaque == 0.0F ? 1.0F : covers;
         this.first = false;
         this.opaque = this.opaque == 0.0F ? covers : 1.0F;

         for (int i = 0; i < 3; i++) {
            this.plain[i] = this.plain[i] * (1.0F - over) + (tintIndex < 0 ? color[i] * over : 0.0F);
            this.tinted[i] = this.tinted[i] * (1.0F - over) + (tintIndex < 0 ? 0.0F : color[i] * over);
         }

         this.tint = Math.max(this.tint, tintIndex);
         return covers;
      }

      private static float average(SpriteContents sprite, float[] color) {
         NativeImage image = sprite.getOriginalImage();
         float red = 0.0F;
         float green = 0.0F;
         float blue = 0.0F;
         float opaque = 0.0F;

         for (int y = 0; y < sprite.height(); y++) {
            for (int x = 0; x < sprite.width(); x++) {
               int pixel = image.getPixelRGBA(x, y);
               float alpha = (pixel >>> 24) / 255.0F;
               red += square(pixel & 0xFF) * alpha;
               green += square(pixel >> 8 & 0xFF) * alpha;
               blue += square(pixel >> 16 & 0xFF) * alpha;
               opaque += alpha;
            }
         }

         if (opaque > 0.0F) {
            color[0] = (float)Math.sqrt(red / opaque);
            color[1] = (float)Math.sqrt(green / opaque);
            color[2] = (float)Math.sqrt(blue / opaque);
         }

         return opaque / (sprite.width() * sprite.height());
      }

      private static float square(int channel) {
         return channel * channel;
      }

      int red(int color) {
         return Math.round(this.plain[0] + this.tinted[0] * (color >> 16 & 0xFF) / 255.0F);
      }

      int green(int color) {
         return Math.round(this.plain[1] + this.tinted[1] * (color >> 8 & 0xFF) / 255.0F);
      }

      int blue(int color) {
         return Math.round(this.plain[2] + this.tinted[2] * (color & 0xFF) / 255.0F);
      }
   }

   private final class Painter implements LandColors, BlockAndTintGetter {
      private final MutableBlockPos pos = new MutableBlockPos();
      private final Map<Paint, Map<Biome, Integer>> tints = new IdentityHashMap<>();
      private final Map<Paint, Int2IntOpenHashMap> numbers = new IdentityHashMap<>();
      private Biome biome;
      private @Nullable BiomeBlend blend;

      @Override
      public void start(LandTile tile) {
         this.blend = BlockPalette.this.paints.isRoomy() ? BiomeBlend.of(tile, Minecraft.getInstance().options.biomeBlendRadius().get()) : null;
      }

      private int tint(Paint paint, BlockState block, Holder<Biome> biome, int x, int z) {
         if (paint.tint < 0) {
            return 0xFFFFFF;
         }

         this.biome = biome.value();
         boolean sameEverywhere = !this.isMixed(x, z) && this.biome.getSpecialEffects().getGrassColorModifier() != GrassColorModifier.SWAMP;
         Map<Biome, Integer> known = this.tints.computeIfAbsent(paint, any -> new IdentityHashMap<>());
         Integer color = sameEverywhere ? known.get(this.biome) : null;
         if (color == null) {
            color = Minecraft.getInstance().getBlockColors().getColor(block, this, this.pos.set(x, 64, z), paint.tint);
            if (sameEverywhere) {
               known.put(this.biome, color);
            }
         }

         return color;
      }

      private boolean isMixed(int x, int z) {
         return this.blend != null && this.blend.isMixed(x, z);
      }

      private int color(BlockState block, boolean side, Holder<Biome> biome, int x, int z) {
         Paint paint = BlockPalette.this.paint(block, side);
         int tint = this.tint(paint, block, biome, x, z);
         if (paint.layers.isEmpty() && !paint.leaves) {
            return LandColors.pack(paint.red(tint), paint.green(tint), paint.blue(tint));
         }

         // fewer different ones, so that more of the land can be drawn in one piece
         int rough = tint & 0xF8F8F8 | (tint & 0xE0E0E0) >> 5;
         return this.numbers.computeIfAbsent(paint, any -> new Int2IntOpenHashMap()).computeIfAbsent(rough, any -> {
            LandPaints.Layer base = paint.layers.isEmpty() ? null : paint.layers.get(0);
            LandPaints.Layer over = paint.layers.size() < 2 ? null : paint.layers.get(1);
            int average = LandColors.pack(paint.red(rough), paint.green(rough), paint.blue(rough));
            return BlockPalette.this.paints.number(base, over, paint.turns, paint.leaves, base == null ? average : rough, average);
         });
      }

      @Override
      public int top(BlockState block, Holder<Biome> biome, int x, int z) {
         return this.color(block, false, biome, x, z);
      }

      @Override
      public int side(BlockState block, Holder<Biome> biome, int x, int z) {
         return this.color(block, true, biome, x, z);
      }

      @Override
      public int water(BlockState water, Holder<Biome> biome, int x, int z, int depth, int ground) {
         if (!(water.getBlock() instanceof LiquidBlock)) {
            return this.top(water, biome, x, z);
         }

         Paint paint = BlockPalette.this.paint(water, false);
         int tint = this.tint(paint, water, biome, x, z);
         float light = (1.0F - paint.opaque) * BlockPalette.light(depth) * 255.0F / 31.0F;
         ground = BlockPalette.this.paints.average(ground);
         return LandColors.pack(
            Math.round(paint.red(tint) * paint.opaque + (ground >> 10 & 31) * light),
            Math.round(paint.green(tint) * paint.opaque + (ground >> 5 & 31) * light),
            Math.round(paint.blue(tint) * paint.opaque + (ground & 31) * light)
         );
      }

      @Override
      public int below(int color, int depth) {
         return this.mix(color, 0, 1.0F - BlockPalette.light(depth));
      }

      @Override
      public int mix(int first, int second, float share) {
         boolean leaves = BlockPalette.this.paints.isLeaves(share < 0.5F ? first : second);
         first = BlockPalette.this.paints.average(first);
         second = BlockPalette.this.paints.average(second);
         int red = Math.round((first >> 10 & 31) * (1.0F - share) + (second >> 10 & 31) * share);
         int green = Math.round((first >> 5 & 31) * (1.0F - share) + (second >> 5 & 31) * share);
         int blue = Math.round((first & 31) * (1.0F - share) + (second & 31) * share);
         int color = red << 10 | green << 5 | blue;
         return leaves ? BlockPalette.this.paints.number(null, null, false, true, color, color) : color;
      }

      @Override
      public int getBlockTint(BlockPos pos, ColorResolver color) {
         return this.isMixed(pos.getX(), pos.getZ()) ? this.blend.color(color, pos.getX(), pos.getZ()) : color.getColor(this.biome, pos.getX(), pos.getZ());
      }

      @Override
      public float getShade(Direction side, boolean shade) {
         return 1.0F;
      }

      @Override
      public LevelLightEngine getLightEngine() {
         throw new UnsupportedOperationException("Distant land has no light engine");
      }

      @Override
      public @Nullable BlockEntity getBlockEntity(BlockPos pos) {
         return null;
      }

      @Override
      public BlockState getBlockState(BlockPos pos) {
         return Blocks.AIR.defaultBlockState();
      }

      @Override
      public FluidState getFluidState(BlockPos pos) {
         return this.getBlockState(pos).getFluidState();
      }

      @Override
      public int getHeight() {
         return 0;
      }

      @Override
      public int getMinBuildHeight() {
         return 0;
      }
   }
}