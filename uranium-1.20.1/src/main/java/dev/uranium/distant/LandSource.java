package dev.uranium.distant;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraft.world.level.levelgen.Aquifer;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseChunk;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.NoiseRouter;
import net.minecraft.world.level.levelgen.NoiseSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.SurfaceRules;
import net.minecraft.world.level.levelgen.WorldGenerationContext;
import net.minecraft.world.level.levelgen.blending.Blender;
import org.jetbrains.annotations.Nullable;

/**
 * What the seed would put into the columns of a tile: the game's own density functions, asked only where the surface is.
 * One for each thread, since the functions remember their last answers.
 */
public final class LandSource {
   private static final int ABOVE_GUESS = 72;
   private final ServerLevel level;
   private final ChunkGenerator generator;
   private final RandomState random;
   private final LandPlants plants;
   private final @Nullable NoiseGeneratorSettings settings;
   private final int bottom;
   private final int sea;
   private DensityFunction density;
   private DensityFunction depth;
   private boolean guesses;
   private int cellHeight;
   private int cells;
   private NoiseChunk noise;
   private final Long2ObjectOpenHashMap<LandSource.Corner> corners = new Long2ObjectOpenHashMap<>();
   private final LandSource.Slopes slopes;
   private Holder<Biome> biome;

   public LandSource(ServerLevel level, LandPlants plants) {
      this.level = level;
      this.plants = plants;
      this.generator = level.getChunkSource().getGenerator();
      this.random = level.getChunkSource().randomState();
      this.bottom = Math.max(level.getMinBuildHeight(), this.generator.getMinY());
      this.sea = this.generator.getSeaLevel();
      this.slopes = new LandSource.Slopes(level);
      this.settings = this.generator instanceof NoiseBasedChunkGenerator noises ? noises.generatorSettings().value() : null;
      if (this.settings != null) {
         NoiseSettings shape = this.settings.noiseSettings();
         NoiseRouter router = this.random.router();
         LandSource.Memory memory = new LandSource.Memory();
         this.density = router.finalDensity().mapAll(memory);
         this.depth = router.depth().mapAll(memory);
         this.cellHeight = shape.getCellHeight();
         this.cells = shape.height() / this.cellHeight;
         double high = this.depth.compute(new DensityFunction.SinglePointContext(0, 0, 0));
         double low = this.depth.compute(new DensityFunction.SinglePointContext(0, 128, 0));
         this.guesses = Math.abs(high - low - 1.0) < 0.01;
         Aquifer.FluidStatus air = new Aquifer.FluidStatus(Integer.MIN_VALUE, Blocks.AIR.defaultBlockState());
         this.noise = new NoiseChunk(1, this.random, 0, 0, shape, DensityFunctions.BeardifierMarker.INSTANCE, this.settings, (x, y, z) -> air, Blender.empty()) {
            @Override
            public int preliminarySurfaceLevel(int x, int z) {
               return LandSource.this.bottom;
            }
         };
      }
   }

   public void fill(LandTile tile) {
      this.corners.clear();
      tile.sea = this.sea;

      for (int x = -1; x <= LandTile.SIZE; x++) {
         for (int z = -1; z <= LandTile.SIZE; z++) {
            int i = LandTile.index(x, z);
            int blockX = tile.blockX(x);
            int blockZ = tile.blockZ(z);
            if (this.settings == null) {
               this.anyColumn(tile, i, blockX, blockZ);
            } else {
               int ground = this.ground(blockX, blockZ, tile.step < 4);
               tile.ground[i] = ground < this.bottom ? LandTile.NONE : (short)ground;
               if (ground < this.sea - 1) {
                  tile.water[i] = (short)(this.sea - 1);
                  tile.wet[i] = this.settings.defaultFluid();
               }
            }

            tile.biome[i] = this.biome(blockX, Math.max(tile.ground[i], tile.water[i]), blockZ);
         }
      }

      if (this.settings != null) {
         this.paint(tile);
      }

      this.freeze(tile);
      this.plants.grow(tile);
   }

   private Holder<Biome> biome(int x, int y, int z) {
      int height = Math.max(y, this.bottom);
      return this.generator.getBiomeSource().getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(height), QuartPos.fromBlock(z), this.random.sampler());
   }

   /** Flat worlds and generators of other mods. */
   private void anyColumn(LandTile tile, int i, int x, int z) {
      NoiseColumn column = this.generator.getBaseColumn(x, z, this.level, this.random);

      for (int y = this.level.getMaxBuildHeight() - 1; y >= this.level.getMinBuildHeight(); y--) {
         BlockState block = column.getBlock(y);
         if (Heightmap.Types.OCEAN_FLOOR.isOpaque().test(block)) {
            tile.ground[i] = (short)y;
            tile.top[i] = block;
            BlockState deep = column.getBlock(Math.max(y - LandTile.DEEP, this.level.getMinBuildHeight()));
            tile.deep[i] = deep.isAir() ? block : deep;
            return;
         }

         if (!block.getFluidState().isEmpty() && tile.water[i] == LandTile.NONE) {
            tile.water[i] = (short)y;
            tile.wet[i] = block;
         }
      }
   }

   /** The highest solid block, or something below the world. */
   int ground(int x, int z, boolean between) {
      int partX = between ? x & 3 : 0;
      int partZ = between ? z & 3 : 0;
      LandSource.Corner first = this.corner(x & -4, z & -4);
      if (partX == 0 && partZ == 0) {
         return this.descend(first, first, first, first, 0.0, 0.0);
      }

      LandSource.Corner east = partX == 0 ? first : this.corner((x & -4) + 4, z & -4);
      LandSource.Corner south = partZ == 0 ? first : this.corner(x & -4, (z & -4) + 4);
      LandSource.Corner both = partX == 0 ? south : (partZ == 0 ? east : this.corner((x & -4) + 4, (z & -4) + 4));
      return this.descend(first, east, south, both, partX / 4.0, partZ / 4.0);
   }

   private int descend(LandSource.Corner first, LandSource.Corner east, LandSource.Corner south, LandSource.Corner both, double partX, double partZ) {
      int cell = Math.min(this.cells - 1, Math.max(Math.max(first.highest, east.highest), Math.max(south.highest, both.highest)));

      for (; cell >= 0; cell--) {
         double low = Mth.lerp2(partX, partZ, first.at(cell), east.at(cell), south.at(cell), both.at(cell));
         double high = Mth.lerp2(partX, partZ, first.at(cell + 1), east.at(cell + 1), south.at(cell + 1), both.at(cell + 1));
         if (low > 0.0 || high > 0.0) {
            for (int y = this.cellHeight - 1; y >= 0; y--) {
               if (Mth.lerp((double)y / this.cellHeight, low, high) > 0.0) {
                  return this.settings.noiseSettings().minY() + cell * this.cellHeight + y;
               }
            }
         }
      }

      return this.bottom - 1;
   }

   private LandSource.Corner corner(int x, int z) {
      return this.corners.computeIfAbsent(ChunkPos.asLong(x, z), key -> new LandSource.Corner(x, z));
   }

   private void paint(LandTile tile) {
      Registry<Biome> biomes = this.level.registryAccess().registryOrThrow(Registries.BIOME);
      this.slopes.tile = tile;
      SurfaceRules.Context context = new SurfaceRules.Context(
         this.random.surfaceSystem(), this.random, this.slopes, this.noise, pos -> this.biome, biomes, new WorldGenerationContext(this.generator, this.level)
      );
      SurfaceRules.SurfaceRule rule = this.settings.surfaceRule().apply(context);

      for (int x = -1; x <= LandTile.SIZE; x++) {
         for (int z = -1; z <= LandTile.SIZE; z++) {
            int i = LandTile.index(x, z);
            int ground = tile.ground[i];
            if (ground != LandTile.NONE) {
               int blockX = tile.blockX(x);
               int blockZ = tile.blockZ(z);
               int water = tile.water[i] == LandTile.NONE ? Integer.MIN_VALUE : tile.water[i] + 1;
               this.slopes.x = x;
               this.slopes.z = z;
               this.slopes.blockX = blockX;
               this.slopes.blockZ = blockZ;
               this.biome = tile.biome[i];
               context.updateXZ(blockX, blockZ);
               tile.top[i] = this.block(context, rule, blockX, ground, blockZ, 1, water);
               tile.deep[i] = this.block(context, rule, blockX, ground - LandTile.DEEP, blockZ, 1 + LandTile.DEEP, water);
               // rules may leave a hole for the sea or for nothing
               if (tile.top[i].isAir() || !tile.top[i].getFluidState().isEmpty()) {
                  tile.top[i] = tile.deep[i];
               }
            }
         }
      }
   }

   private BlockState block(SurfaceRules.Context context, SurfaceRules.SurfaceRule rule, int x, int y, int z, int above, int water) {
      context.updateY(above, 64, water, x, y, z);
      BlockState block = rule.tryApply(x, y, z);
      return block == null || block.isAir() ? this.settings.defaultBlock() : block;
   }

   private void freeze(LandTile tile) {
      MutableBlockPos pos = new MutableBlockPos();

      for (int x = -1; x <= LandTile.SIZE; x++) {
         for (int z = -1; z <= LandTile.SIZE; z++) {
            int i = LandTile.index(x, z);
            int surface = Math.max(tile.ground[i], tile.water[i]);
            if (surface != LandTile.NONE && tile.biome[i].value().coldEnoughToSnow(pos.set(tile.blockX(x), surface + 1, tile.blockZ(z)))) {
               if (tile.water[i] <= tile.ground[i]) {
                  tile.snow[i] = tile.biome[i].value().hasPrecipitation();
               } else if (tile.wet[i].is(Blocks.WATER)) {
                  tile.wet[i] = Blocks.ICE.defaultBlockState();
               }
            }
         }
      }
   }

   /** Densities at one of the places between which the game takes the middle. */
   private final class Corner {
      private final int x;
      private final int z;
      private final double[] values = new double[LandSource.this.cells + 1];
      private final int highest;

      Corner(int x, int z) {
         this.x = x;
         this.z = z;
         Arrays.fill(this.values, Double.NaN);
         int cell = LandSource.this.cells;
         if (LandSource.this.guesses) {
            double surface = 128.0 * LandSource.this.depth.compute(new DensityFunction.SinglePointContext(x, 0, z));
            int from = (int)Math.floor((surface + ABOVE_GUESS - LandSource.this.settings.noiseSettings().minY()) / LandSource.this.cellHeight);
            cell = Mth.clamp(from, 0, LandSource.this.cells);

            while (cell < LandSource.this.cells && this.at(cell) > 0.0) {
               cell++;
            }
         }

         while (cell > 0 && this.at(cell) <= 0.0) {
            cell--;
         }

         this.highest = cell;
      }

      double at(int cell) {
         double value = this.values[cell];
         if (Double.isNaN(value)) {
            int y = LandSource.this.settings.noiseSettings().minY() + cell * LandSource.this.cellHeight;
            value = LandSource.this.density.compute(new DensityFunction.SinglePointContext(this.x, y, this.z));
            this.values[cell] = value;
         }

         return value;
      }
   }

   /** Rules for steep places ask for the heights of the blocks beside. */
   private static final class Slopes extends ProtoChunk {
      private LandTile tile;
      private int x;
      private int z;
      private int blockX;
      private int blockZ;

      Slopes(ServerLevel level) {
         super(ChunkPos.ZERO, UpgradeData.EMPTY, level, level.registryAccess().registryOrThrow(Registries.BIOME), null);
      }

      @Override
      public int getHeight(Heightmap.Types type, int x, int z) {
         int here = this.tile.ground[LandTile.index(this.x, this.z)];
         int byX = x - (this.blockX & 15);
         int byZ = z - (this.blockZ & 15);
         int next = this.tile.ground[LandTile.index(Mth.clamp(this.x + byX, -1, LandTile.SIZE), Mth.clamp(this.z + byZ, -1, LandTile.SIZE))];
         return next == LandTile.NONE ? here : here + Math.round((float)(next - here) / this.tile.step);
      }
   }

   /** Does what the marks in the functions ask for, but only for one place at a time. */
   private static final class Memory implements DensityFunction.Visitor {
      private final Map<DensityFunction, DensityFunction> made = new IdentityHashMap<>();
      private final Map<DensityFunction, DensityFunction> equal = new java.util.HashMap<>();

      @Override
      public DensityFunction apply(DensityFunction function) {
         return this.made.computeIfAbsent(function, key -> {
            if (key instanceof DensityFunctions.HolderHolder holder) {
               return holder.function().value();
            } else if (key instanceof DensityFunctions.MarkerOrMarked marker) {
               return this.equal.computeIfAbsent(marker, same -> switch (marker.type()) {
                  case FlatCache -> new LandSource.Last(marker.wrapped(), true, true);
                  case Cache2D -> new LandSource.Last(marker.wrapped(), true, false);
                  case CacheOnce -> new LandSource.Last(marker.wrapped(), false, false);
                  default -> marker.wrapped();
               });
            } else {
               return key;
            }
         });
      }
   }

   private static final class Last implements DensityFunction {
      private final DensityFunction function;
      private final boolean flat;
      private final boolean quart;
      private int x = Integer.MIN_VALUE;
      private int y;
      private int z;
      private double value;

      Last(DensityFunction function, boolean flat, boolean quart) {
         this.function = function;
         this.flat = flat;
         this.quart = quart;
      }

      @Override
      public double compute(DensityFunction.FunctionContext place) {
         int x = place.blockX();
         int y = this.flat ? 0 : place.blockY();
         int z = place.blockZ();
         if (x != this.x || y != this.y || z != this.z) {
            this.value = this.function.compute(this.quart ? new DensityFunction.SinglePointContext(x & -4, 0, z & -4) : place);
            this.x = x;
            this.y = y;
            this.z = z;
         }

         return this.value;
      }

      @Override
      public void fillArray(double[] values, DensityFunction.ContextProvider places) {
         places.fillAllDirectly(values, this);
      }

      @Override
      public DensityFunction mapAll(DensityFunction.Visitor visitor) {
         return visitor.apply(this);
      }

      @Override
      public double minValue() {
         return this.function.minValue();
      }

      @Override
      public double maxValue() {
         return this.function.maxValue();
      }

      @Override
      public KeyDispatchDataCodec<? extends DensityFunction> codec() {
         throw new UnsupportedOperationException("Only lives in memory");
      }
   }
}