package dev.uranium.distant;

import net.minecraft.util.Mth;
import java.util.Arrays;
import java.util.BitSet;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkSource;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gameevent.GameEvent.Context;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.XoroshiroRandomSource;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.ticks.BlackholeTickAccess;
import net.minecraft.world.ticks.LevelTickAccess;
import javax.annotation.Nullable;

public final class PlantWorld implements WorldGenLevel {
   static final int TALL = 64;
   static final int DEEP = 12;
   static final int UNTOUCHED = 0;
   static final int REMOVED = 1;
   /** The coarsest piece with trees of its own, and a chunk around it. */
   static final int COLUMNS = 160 * 160;
   private static final BlockState AIR = Blocks.AIR.defaultBlockState();
   private static final BlockState WATER = Blocks.WATER.defaultBlockState();
   private final ServerLevel level;
   private final ProtoChunk chunk;
   private final RandomSource random = RandomSource.create(0L);
   private final BiomeManager zoom;
   final short[] ground = new short[COLUMNS];
   final short[] surface = new short[COLUMNS];
   final BlockState[] soil = new BlockState[COLUMNS];
   final Holder<Biome>[] biomes = new Holder[COLUMNS];
   private final byte[] grown = new byte[COLUMNS * 76];
   private final short[] lowest = new short[COLUMNS];
   private final short[] highest = new short[COLUMNS];
   private final short[] solid = new short[COLUMNS];
   private final int[] dirty = new int[COLUMNS];
   private int dirtyCount;
   final BitSet growHere = new BitSet();
   final WorldgenRandom growRandom = new WorldgenRandom(new XoroshiroRandomSource(0L));
   private final BlockState[] kinds = new BlockState[256];
   private final boolean[] isSolid = new boolean[256];
   private int kindCount;
   private int lastKind;
   private int minX;
   private int minZ;
   private int size;

   PlantWorld(ServerLevel level) {
      this.level = level;
      this.chunk = new PlantWorld.NoChunk(level);
      this.zoom = new BiomeManager((x, y, z) -> this.biomes[this.column(x << 2, z << 2)], BiomeManager.obfuscateSeed(level.getSeed()));
      Arrays.fill(this.lowest, (short)32767);
      Arrays.fill(this.highest, (short)-32768);
      Arrays.fill(this.solid, (short)-32768);
   }

   void reset(int minX, int minZ, int size) {
      this.minX = minX;
      this.minZ = minZ;
      this.size = size;

      for (int i = 0; i < this.dirtyCount; i++) {
         int col = this.dirty[i];
         Arrays.fill(this.grown, col * 76, (col + 1) * 76, (byte)0);
         this.lowest[col] = 32767;
         this.highest[col] = -32768;
         this.solid[col] = -32768;
      }

      this.dirtyCount = 0;
      this.kinds[0] = AIR;
      this.kinds[1] = AIR;
      this.kindCount = 2;
      this.lastKind = 1;
   }

   int kindCount() {
      return this.kindCount;
   }

   int size() {
      return this.size;
   }

   int minX() {
      return this.minX;
   }

   int minZ() {
      return this.minZ;
   }

   int column(int blockX, int blockZ) {
      return Mth.clamp(blockX - this.minX, 0, this.size - 1) * this.size + Mth.clamp(blockZ - this.minZ, 0, this.size - 1);
   }

   int highest(int column) {
      int y = this.highest[column];

      while (y > this.surface[column] && this.grown(column, y).isAir()) {
         y--;
      }

      return y;
   }

   BlockState grown(int column, int y) {
      return y <= this.surface[column] ? AIR : this.block(this.kind(column, y));
   }

   int kind(int column, int y) {
      int at = y - this.surface[column] - 1 + 12;
      return at >= 0 && at < 76 ? this.grown[column * 76 + at] & 0xFF : 0;
   }

   BlockState block(int kind) {
      return this.kinds[kind];
   }

   int lowestChange(int column) {
      return this.lowest[column];
   }

   int highestChange(int column) {
      return Math.max(this.highest[column], this.lowest[column] == 32767 ? -32768 : this.surface[column]);
   }

   private int kind(BlockState state) {
      if (this.kinds[this.lastKind] == state) {
         return this.lastKind;
      }

      int kind = 1;

      while (kind < this.kindCount && this.kinds[kind] != state) {
         kind++;
      }

      if (kind == this.kindCount) {
         if (kind == this.kinds.length) {
            return 2;
         }

         this.isSolid[kind] = Types.OCEAN_FLOOR.isOpaque().test(state);
         this.kinds[this.kindCount++] = state;
      }

      this.lastKind = kind;
      return kind;
   }

   @Override
   public BlockState getBlockState(BlockPos pos) {
      int column = this.column(pos.getX(), pos.getZ());
      int y = pos.getY();
      if (y > this.surface[column]) {
         return this.isInside(pos) ? this.grown(column, y) : AIR;
      }

      int kind = this.isInside(pos) ? this.kind(column, y) : 0;
      if (kind != 0) {
         return this.block(kind);
      }

      int deep = this.ground[column] - y;
      if (deep <= 0) {
         return deep < 0 ? WATER : this.soil[column];
      }

      return Blocks.STONE.defaultBlockState();
   }

   private boolean isInside(BlockPos pos) {
      int x = pos.getX() - this.minX;
      int z = pos.getZ() - this.minZ;
      return x >= 0 && z >= 0 && x < this.size && z < this.size;
   }

   @Override
   public boolean setBlock(BlockPos pos, BlockState state, int flags, int limit) {
      if (!this.isInside(pos)) {
         return true;
      }

      int column = this.column(pos.getX(), pos.getZ());
      int y = pos.getY();
      int at = y - this.surface[column] - 1 + 12;
      if (at >= 0 && at < 76) {
         int kind = state.isAir() ? (at < 12 ? 1 : 0) : this.kind(state);
         this.grown[column * 76 + at] = (byte)kind;
         if (this.lowest[column] == 32767) {
            this.dirty[this.dirtyCount++] = column;
         }

         this.lowest[column] = (short)Math.min(this.lowest[column], y);
         if (kind > 1) {
            this.highest[column] = (short)Math.max(this.highest[column], y);
            if (this.isSolid[kind]) {
               this.solid[column] = (short)Math.max(this.solid[column], y);
            }
         }

         return true;
      } else {
         return true;
      }
   }

   @Override
   public int getHeight(Types type, int x, int z) {
      int column = this.column(x, z);

      return 1 + switch (type) {
         case WORLD_SURFACE_WG -> this.surface[column];
         case OCEAN_FLOOR_WG -> this.ground[column];
         case WORLD_SURFACE -> Math.max(this.surface[column], this.highest(column));
         case OCEAN_FLOOR -> Math.max(this.ground[column], this.solid[column]);
         case MOTION_BLOCKING -> Math.max(this.surface[column], this.solid[column]);
         case MOTION_BLOCKING_NO_LEAVES -> {
            int y = this.solid[column];

            while (y > this.surface[column] && (this.grown(column, y).isAir() || this.grown(column, y).is(BlockTags.LEAVES))) {
               y--;
            }

            yield Math.max(this.surface[column], y);
         }
      };
   }

   @Override
   public BiomeManager getBiomeManager() {
      return this.zoom;
   }

   @Override
   public Holder<Biome> getUncachedNoiseBiome(int x, int y, int z) {
      return this.biomes[this.column(x << 2, z << 2)];
   }

   @Override
   public float getShade(Direction side, boolean shade) {
      return 1.0F;
   }

   @Override
   public FluidState getFluidState(BlockPos pos) {
      return this.getBlockState(pos).getFluidState();
   }

   @Override
   public boolean isStateAtPosition(BlockPos pos, Predicate<BlockState> predicate) {
      return predicate.test(this.getBlockState(pos));
   }

   @Override
   public boolean isFluidAtPosition(BlockPos pos, Predicate<FluidState> predicate) {
      return predicate.test(this.getFluidState(pos));
   }

   @Override
   public boolean removeBlock(BlockPos pos, boolean movedByPiston) {
      return this.setBlock(pos, AIR, 3, 0);
   }

   @Override
   public boolean destroyBlock(BlockPos pos, boolean dropResources, @Nullable Entity breaker, int limit) {
      return this.setBlock(pos, AIR, 3, 0);
   }

   @Override
   public @Nullable BlockEntity getBlockEntity(BlockPos pos) {
      BlockState state = this.getBlockState(pos);
      return state.is(Blocks.BEE_NEST) ? new BeehiveBlockEntity(pos, state) : null;
   }

   @Override
   public long getSeed() {
      return this.level.getSeed();
   }

   @Override
   public int getSeaLevel() {
      return this.level.getChunkSource().getGenerator().getSeaLevel();
   }

   @Override
   public DimensionType dimensionType() {
      return this.level.dimensionType();
   }

   @Override
   public RegistryAccess registryAccess() {
      return this.level.registryAccess();
   }

   @Override
   public FeatureFlagSet enabledFeatures() {
      return this.level.enabledFeatures();
   }

   @Override
   public LevelLightEngine getLightEngine() {
      return this.level.getLightEngine();
   }

   @Override
   public WorldBorder getWorldBorder() {
      return this.level.getWorldBorder();
   }

   @Override
   public ServerLevel getLevel() {
      return this.level;
   }

   @Override
   public LevelData getLevelData() {
      return this.level.getLevelData();
   }

   @Override
   public DifficultyInstance getCurrentDifficultyAt(BlockPos pos) {
      return new DifficultyInstance(this.level.getDifficulty(), 0L, 0L, 0.0F);
   }

   @Override
   public @Nullable MinecraftServer getServer() {
      return this.level.getServer();
   }

   @Override
   public ChunkSource getChunkSource() {
      throw new UnsupportedOperationException("Far land has no chunks");
   }

   @Override
   public ChunkAccess getChunk(int chunkX, int chunkZ, ChunkStatus status, boolean loadOrGenerate) {
      return this.chunk;
   }

   @Override
   public boolean hasChunk(int chunkX, int chunkZ) {
      return true;
   }

   @Override
   public RandomSource getRandom() {
      return this.random;
   }

   @Override
   public LevelTickAccess<Block> getBlockTicks() {
      return BlackholeTickAccess.emptyLevelList();
   }

   @Override
   public LevelTickAccess<Fluid> getFluidTicks() {
      return BlackholeTickAccess.emptyLevelList();
   }

   @Override
   public long nextSubTickCount() {
      return 0L;
   }

   @Override
   public int getSkyDarken() {
      return 0;
   }

   @Override
   public boolean isClientSide() {
      return false;
   }

   @Override
   public void playSound(@Nullable Player except, BlockPos pos, SoundEvent sound, SoundSource source, float volume, float pitch) {
   }

   @Override
   public void addParticle(ParticleOptions particle, double x, double y, double z, double speedX, double speedY, double speedZ) {
   }

   @Override
   public void levelEvent(@Nullable Player source, int type, BlockPos pos, int data) {
   }

   @Override
   public void gameEvent(Holder<GameEvent> event, Vec3 position, Context context) {
   }

   @Override
   public List<Entity> getEntities(@Nullable Entity except, AABB area, Predicate<? super Entity> selector) {
      return List.of();
   }

   @Override
   public <T extends Entity> List<T> getEntities(EntityTypeTest<Entity, T> type, AABB area, Predicate<? super T> selector) {
      return List.of();
   }

   @Override
   public List<? extends Player> players() {
      return List.of();
   }

   private static final class NoChunk extends ProtoChunk {
      NoChunk(ServerLevel level) {
         super(ChunkPos.ZERO, UpgradeData.EMPTY, level, level.registryAccess().registryOrThrow(Registries.BIOME), null);
      }

      @Override
      public void markPosForPostprocessing(BlockPos pos) {
      }
   }
}
