package dev.uranium.distant;

import net.minecraft.util.Mth;
import dev.uranium.Uranium;
import java.util.ArrayList;
import java.util.Arrays;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import java.util.BitSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.FeatureSorter.StepFeatureData;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.HugeMushroomBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.GenerationStep.Decoration;
import net.minecraft.world.level.levelgen.feature.AbstractHugeMushroomFeature;
import net.minecraft.world.level.levelgen.feature.BambooFeature;
import net.minecraft.world.level.levelgen.feature.DiskFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.IcebergFeature;
import net.minecraft.world.level.levelgen.feature.SimpleBlockFeature;
import net.minecraft.world.level.levelgen.feature.IceSpikeFeature;
import net.minecraft.world.level.levelgen.feature.TreeFeature;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

public final class LandPlants {
   private static final int SAMPLE = 64;
   /** Up to here, every tree stands where it really is. Further away, several of them would share a column anyway. */
   private static final int LAST_TRUE = 2;
   private static final int FIRST_GUESSED = LAST_TRUE + 1;
   private static final int AROUND = 16;
   private static final float WOOD = 0.3F;
   private static final double SMALL = 0.35;
   private final ServerLevel level;
   private final ChunkGenerator generator;
   private final int sea;
   private final LandPlants.Plant[] plants;
   private final Map<Biome, BitSet> byBiome = new IdentityHashMap<>();
   private final Map<LandPlants.Place, LandPlants.Sample[]> samples = new ConcurrentHashMap<>();
   private final ThreadLocal<PlantWorld> worlds;
   private final Neighbors neighbors = new Neighbors();
   private final Set<PlacedFeature> failed = ConcurrentHashMap.newKeySet();
   private final Map<BlockState, LandPlants.Form> forms = new ConcurrentHashMap<>();

   public LandPlants(ServerLevel level, ChunkGenerator generator) {
      this.level = level;
      this.generator = generator;
      this.sea = generator.getSeaLevel();
      this.worlds = ThreadLocal.withInitial(() -> new PlantWorld(level));
      List<LandPlants.Plant> plants = new ArrayList<>();
      List<StepFeatureData> steps = generator.featuresPerStep.get();

      for (int step = 0; step < steps.size(); step++) {
         for (PlacedFeature feature : steps.get(step).features()) {
            if (isLarge(feature) || this.comesBefore(feature, step)) {
               plants.add(new LandPlants.Plant(feature, steps.get(step).indexMapping().applyAsInt(feature), step));
            }
         }
      }

      this.plants = plants.toArray(LandPlants.Plant[]::new);

      for (Holder<Biome> biome : generator.getBiomeSource().possibleBiomes()) {
         BitSet here = new BitSet();
         List<HolderSet<PlacedFeature>> features = generator.getBiomeGenerationSettings(biome).features();

         for (int i = 0; i < this.plants.length; i++) {
            LandPlants.Plant plant = this.plants[i];
            if (plant.step < features.size() && features.get(plant.step).stream().anyMatch(holder -> holder.value() == plant.feature)) {
               here.set(i);
            }
         }

         this.byBiome.put(biome.value(), here);
      }
   }

   private static boolean isLarge(PlacedFeature feature) {
      return feature.getFeatures().map(ConfiguredFeature::feature).anyMatch(LandPlants::isLarge);
   }

   private boolean comesBefore(PlacedFeature feature, int step) {
      if (feature.getFeatures().map(ConfiguredFeature::feature).anyMatch(part -> part instanceof DiskFeature)) {
         return step < Decoration.VEGETAL_DECORATION.ordinal();
      }

      if (step == Decoration.VEGETAL_DECORATION.ordinal()
         && !feature.getFeatures().map(ConfiguredFeature::feature).noneMatch(part -> part instanceof SimpleBlockFeature || part instanceof BambooFeature)) {
         for (Holder<Biome> biome : this.generator.getBiomeSource().possibleBiomes()) {
            List<HolderSet<PlacedFeature>> features = this.generator.getBiomeGenerationSettings(biome).features();
            boolean found = false;

            for (Holder<PlacedFeature> next : step < features.size() ? features.get(step) : HolderSet.<PlacedFeature>direct()) {
               if (found && isLarge(next.value())) {
                  return true;
               }

               found |= next.value() == feature;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   private static boolean isLarge(Feature<?> feature) {
      return feature instanceof TreeFeature
         || feature instanceof AbstractHugeMushroomFeature
         || feature instanceof IcebergFeature
         || feature instanceof IceSpikeFeature;
   }

   private void growAll(PlantWorld world) {
      WorldgenRandom random = world.growRandom;
      BitSet here = world.growHere;
      int size = world.size();
      int minSection = this.level.getMinBuildHeight();

      for (int chunkX = 0; chunkX < size; chunkX += 16) {
         for (int chunkZ = 0; chunkZ < size; chunkZ += 16) {
            here.clear();
            Biome last = null;

            for (int x = Math.max(chunkX - 2, 2); x < Math.min(chunkX + 20, size); x += 4) {
               for (int z = Math.max(chunkZ - 2, 2); z < Math.min(chunkZ + 20, size); z += 4) {
                  Biome biome = world.biomes[x * size + z].value();
                  if (biome != last) {
                     last = biome;
                     BitSet plants = this.byBiome.get(biome);
                     if (plants != null) {
                        here.or(plants);
                     }
                  }
               }
            }

            if (!here.isEmpty()) {
               BlockPos origin = new BlockPos(world.minX() + chunkX, minSection, world.minZ() + chunkZ);
               long seed = random.setDecorationSeed(this.level.getSeed(), origin.getX(), origin.getZ());

               for (int i = here.nextSetBit(0); i >= 0; i = here.nextSetBit(i + 1)) {
                  LandPlants.Plant plant = this.plants[i];
                  random.setFeatureSeed(seed, plant.index, plant.step);

                  try {
                     plant.feature.placeWithBiomeCheck(world, this.generator, random, origin);
                  } catch (RuntimeException | LinkageError e) {
                     this.complain(plant.feature, e);
                  }
               }
            }
         }
      }
   }

   private void complain(PlacedFeature feature, Throwable e) {
      if (this.failed.add(feature)) {
         Uranium.LOGGER
            .error(
               "Could not let {} grow on distant land. It may be missing there",
               this.level.registryAccess().registryOrThrow(Registries.PLACED_FEATURE).getKey(feature),
               e
            );
      }
   }

   private boolean isCold(Holder<Biome> biome, int x, int y, int z) {
      return biome.value().coldEnoughToSnow(new BlockPos(x, y, z));
   }

   private LandPlants.Form form(BlockState block) {
      return this.forms.computeIfAbsent(block, any -> {
         if (block.is(BlockTags.LEAVES) || block.is(BlockTags.LOGS) || block.getBlock() instanceof HugeMushroomBlock) {
            return LandPlants.Form.PLANT;
         } else if (!(block.getBlock() instanceof LiquidBlock) && !(block.getBlock() instanceof IronBarsBlock) && !(block.getBlock() instanceof DoorBlock)) {
            return isLarge(block) ? LandPlants.Form.SOLID : LandPlants.Form.NOTHING;
         } else {
            return LandPlants.Form.SOLID;
         }
      });
   }

   static boolean isLarge(BlockState block) {
      if (block.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty() && !block.is(Blocks.POWDER_SNOW)) {
         return false;
      }

      double volume = 0.0;

      for (AABB box : block.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).toAabbs()) {
         volume += box.getXsize() * box.getYsize() * box.getZsize();
      }

      return volume >= 0.35;
   }

   static float visibleCover(int step) {
      return step == 1 ? 0.0F : (step == 2 ? 0.5F : 0.3F);
   }

   public void grow(LandTile tile) {
      if (tile.level <= LAST_TRUE) {
         this.growTrue(tile);
         return;
      }

      int round = tile.step / 4;
      Holder<Biome> lastBiome = null;
      BlockState lastSoil = null;
      int lastDepth = -1;
      LandPlants.Sample lastSample = null;
      Biome lastEmptyBiome = null;

      for (int x = -1; x <= 32; x++) {
         for (int z = -1; z <= 32; z++) {
            int i = LandTile.index(x, z);
            BlockState soil = tile.top[i];
            Holder<Biome> biomeHolder = tile.biome[i];
            Biome biome = biomeHolder.value();
            if (soil != null && biome != lastEmptyBiome) {
               int depth = tile.water[i] == -32768 ? 0 : Math.max(0, tile.water[i] - tile.ground[i]);
               int depthKey = depth > 2 ? 20 : depth;
               LandPlants.Sample sample;
               if (biomeHolder == lastBiome && soil == lastSoil && depthKey == lastDepth) {
                  sample = lastSample;
               } else {
                  BitSet plants = this.byBiome.get(biome);
                  if (plants == null || plants.isEmpty()) {
                     lastEmptyBiome = biome;
                     continue;
                  }

                  LandPlants.Sample[] levels = this.samples.computeIfAbsent(new LandPlants.Place(biomeHolder, soil, depthKey), this::sample);
                  sample = levels[Math.min(tile.level, FIRST_GUESSED + levels.length - 1) - FIRST_GUESSED];
                  lastBiome = biomeHolder;
                  lastSoil = soil;
                  lastDepth = depthKey;
                  lastSample = sample;
               }

               int luck = (tile.x / tile.step + x) * 739982445 ^ (tile.z / tile.step + z) * 695872825;
               luck ^= luck >>> 15;
               luck *= 1531715373;
               int cell = (luck >>> 16) % sample.height.length;
               this.stand(tile, x, z, sample, cell, 0.3F, round, 1);
            }
         }
      }
   }

   private void stand(LandTile tile, int x, int z, LandPlants.Sample sample, int cell, float needed, int round, int under) {
      int i = LandTile.index(x, z);
      if (sample.leaves[cell] != null) {
         tile.leaves[i] = sample.leaves[cell];
         tile.cover[i] = sample.cover[cell];
         if (sample.cover[cell] >= needed) {
            int surface = Math.max(tile.ground[i], tile.water[i]);
            int crown = surface + Math.max(1, Math.round((float)sample.height[cell] / round) * round);
            tile.crown[i] = (short)crown;
            tile.under[i] = (short)Math.min(crown, surface + under);
            tile.trunk[i] = sample.stem[cell];
            tile.snowyCrown[i] = this.isCold(tile.biome[i], tile.blockX(x), crown + 1, tile.blockZ(z));
         }
      }
   }

   /** The trees that the world itself will grow here, so that none of them moves when the real chunks come. */
   private void growTrue(LandTile tile) {
      boolean some = false;

      for (Holder<Biome> biome : tile.biome) {
         BitSet plants = this.byBiome.get(biome.value());
         some |= plants != null && !plants.isEmpty();
      }

      Neighbors.Land[] around = this.neighbors.around(tile);
      if (some) {
         PlantWorld world = this.worlds.get();
         world.reset(tile.x - AROUND, tile.z - AROUND, tile.step * 32 + 2 * AROUND);
         cover(world, tile, around);
         this.growAll(world);
         LandPlants.Sample sample = new LandPlants.Sample(34 * 34);
         float needed = visibleCover(tile.step);

         for (int x = -1; x <= 32; x++) {
            for (int z = -1; z <= 32; z++) {
               int i = LandTile.index(x, z);
               int surface = Math.max(tile.ground[i], tile.water[i]);
               if (surface != -32768) {
                  this.measure(world, (AROUND + x * tile.step) * world.size() + AROUND + z * tile.step, tile.step, surface, sample, i);
                  this.stand(tile, x, z, sample, i, needed, 1, sample.under[i]);
               }
            }
         }
      }
   }

   private static void cover(PlantWorld world, LandTile tile, Neighbors.Land[] around) {
      int step = tile.step;
      int wide = step * 32;

      for (int x = 0; x < world.size(); x++) {
         for (int z = 0; z < world.size(); z++) {
            int blockX = x - AROUND;
            int blockZ = z - AROUND;
            int sideX = Math.floorDiv(blockX, wide);
            int sideZ = Math.floorDiv(blockZ, wide);
            Neighbors.Land land = around[(sideX + 1) * 3 + sideZ + 1];
            if (land == null) {
               land = around[4];
               blockX = Mth.clamp(blockX, -step, wide + step - 1);
               blockZ = Mth.clamp(blockZ, -step, wide + step - 1);
            } else {
               blockX -= sideX * wide;
               blockZ -= sideZ * wide;
            }

            int i = LandTile.index(blockX >> tile.level, blockZ >> tile.level);
            int to = x * world.size() + z;
            int ground = between(land.ground(), i, blockX & step - 1, blockZ & step - 1, step);
            world.ground[to] = (short)ground;
            world.surface[to] = (short)Math.max(ground, land.water()[i]);
            world.soil[to] = land.top()[i] == null ? Blocks.STONE.defaultBlockState() : land.top()[i];
            world.biomes[to] = land.biome()[i];
         }
      }
   }

   /** Coarser pieces only know the ground at every second or fourth block. */
   private static int between(short[] ground, int i, int partX, int partZ, int step) {
      int here = ground[i];
      if (partX == 0 && partZ == 0) {
         return here;
      }

      int nextX = i + 34 < ground.length ? ground[i + 34] : here;
      int nextZ = i % 34 < 33 ? ground[i + 1] : here;
      int both = i + 34 < ground.length && i % 34 < 33 ? ground[i + 35] : here;
      if (here == -32768 || nextX == -32768 || nextZ == -32768 || both == -32768) {
         return here;
      }

      int sum = (here * (step - partX) + nextX * partX) * (step - partZ) + (nextZ * (step - partX) + both * partX) * partZ;
      return Math.floorDiv(sum + step * step / 2, step * step);
   }

   private static BlockState upright(BlockState log) {
      return log.trySetValue(BlockStateProperties.AXIS, Axis.Y);
   }

   private LandPlants.Sample[] sample(LandPlants.Place place) {
      PlantWorld world = this.worlds.get();
      world.reset(0, 0, SAMPLE);
      int surface = this.sea - 1 + (place.depth == 0 ? 10 : 0);
      Arrays.fill(world.surface, (short)surface);
      Arrays.fill(world.ground, (short)(surface - place.depth));
      Arrays.fill(world.soil, place.soil);
      Arrays.fill(world.biomes, place.biome);
      this.growAll(world);
      List<LandPlants.Sample> levels = new ArrayList<>();

      for (int step = 1 << FIRST_GUESSED; step <= SAMPLE; step *= 2) {
         int wide = SAMPLE / step;
         LandPlants.Sample sample = new LandPlants.Sample(wide * wide);

         for (int cell = 0; cell < wide * wide; cell++) {
            this.measure(world, cell / wide * step * SAMPLE + cell % wide * step, step, surface, sample, cell);
         }

         levels.add(sample);
      }

      return levels.toArray(LandPlants.Sample[]::new);
   }

   /** All heights count from the given one, the ground below single columns may be higher or lower. */
   private void measure(PlantWorld world, int first, int step, int surface, LandPlants.Sample sample, int cell) {
      int covered = 0;
      int height = 0;
      int tallest = Integer.MIN_VALUE;
      int under = Integer.MAX_VALUE;

      for (int x = 0; x < step; x++) {
         for (int z = 0; z < step; z++) {
            int column = first + x * world.size() + z;
            int ground = world.surface[column];
            int top = world.highest(column);

            while (step <= 4 && top > ground && this.form(world.grown(column, top)) == LandPlants.Form.NOTHING) {
               top--;
            }

            if (top > ground) {
               covered++;
               height += top - surface;
               int low = ground + 1;

               for (BlockState block = world.grown(column, low);
                  low < top && (block.isAir() || block.is(BlockTags.LOGS) || step <= 4 && this.form(block) == LandPlants.Form.NOTHING);
                  block = world.grown(column, ++low)
               ) {
                  if (block.is(BlockTags.LOGS) && step <= 4) {
                     sample.stem[cell] = upright(block);
                  }
               }

               under = Math.min(under, low - surface);
               if (top - surface > tallest) {
                  tallest = top - surface;
                  sample.leaves[cell] = world.grown(column, top);
               }
            }
         }
      }

      sample.under[cell] = (short)(covered == 0 ? 1 : Math.max(1, under));
      sample.cover[cell] = (float)covered / (step * step);
      sample.height[cell] = (short)(covered == 0 ? 0 : Math.round(((float)height / covered + tallest) / 2.0F));
   }

   private enum Form {
      NOTHING,
      PLANT,
      SOLID;
   }

   private record Place(Holder<Biome> biome, BlockState soil, int depth) {
   }

   private record Plant(PlacedFeature feature, int index, int step) {
   }

   private static final class Sample {
      private final short[] height;
      private final float[] cover;
      private final BlockState[] leaves;
      private final short[] under;
      private final BlockState[] stem;

      Sample(int cells) {
         this.under = new short[cells];
         this.stem = new BlockState[cells];
         this.height = new short[cells];
         this.cover = new float[cells];
         this.leaves = new BlockState[cells];
      }
   }
}
