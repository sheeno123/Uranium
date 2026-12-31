package dev.uranium.selftest;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.lighting.ChunkSkyLightSources;
import net.minecraft.world.level.lighting.LightEngine;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

final class ServerChecks {
   private static final Random RANDOM = new Random(7);
   private static final Block[] SHAPES = {
      Blocks.STONE, Blocks.OAK_FENCE, Blocks.COBBLESTONE_WALL, Blocks.OAK_STAIRS, Blocks.STONE_SLAB, Blocks.SNOW, Blocks.CAULDRON, Blocks.ANVIL,
      Blocks.GRASS_BLOCK, Blocks.WATER, Blocks.COBWEB, Blocks.SCAFFOLDING, Blocks.POWDER_SNOW, Blocks.OAK_FENCE_GATE, Blocks.CHEST, Blocks.WHEAT, Blocks.LAVA_CAULDRON
   };
   private static BlockPos center;

   static void build(ServerLevel level, ServerPlayer player) {
      center = new BlockPos(player.getBlockX(), 200, player.getBlockZ());
      for (BlockPos pos : BlockPos.betweenClosed(center.offset(-24, -1, -24), center.offset(24, -1, 24))) {
         level.setBlock(pos, Blocks.GRASS_BLOCK.defaultBlockState(), 3);
      }

      scatter(level);
      level.setBlock(center.offset(20, 0, 0), Blocks.BELL.defaultBlockState(), 3);
      level.setBlock(center.offset(20, 0, 4), Blocks.LECTERN.defaultBlockState(), 3);
      level.setBlock(center.offset(-20, 0, 4), Blocks.BARREL.defaultBlockState(), 3);

      // closed room with one torch
      for (BlockPos pos : BlockPos.betweenClosed(center.offset(12, 0, 12), center.offset(18, 6, 18))) {
         level.setBlock(pos, Blocks.STONE.defaultBlockState(), 3);
      }

      for (BlockPos pos : BlockPos.betweenClosed(center.offset(13, 1, 13), center.offset(17, 5, 17))) {
         level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
      }

      level.setBlock(center.offset(13, 1, 13), Blocks.TORCH.defaultBlockState(), 3);
      level.setBlock(center.offset(-20, 8, -20), Blocks.SAND.defaultBlockState(), 3);
      player.teleportTo(center.getX() + 0.5, center.getY() + 9, center.getZ() + 0.5);
      player.getAbilities().flying = true;
      player.onUpdateAbilities();

      // cows nobody can see
      BlockPos cave = center.atY(-30);
      for (BlockPos pos : BlockPos.betweenClosed(cave.offset(-3, -1, -3), cave.offset(3, 4, 3))) {
         boolean inside = Math.abs(pos.getX() - cave.getX()) < 3 && Math.abs(pos.getZ() - cave.getZ()) < 3 && pos.getY() >= cave.getY() && pos.getY() < cave.getY() + 4;
         level.setBlock(pos, (inside ? Blocks.AIR : Blocks.STONE).defaultBlockState(), 3);
      }

      for (int i = 0; i < 20; i++) {
         Entity cow = EntityType.COW.create(level);
         cow.moveTo(cave.getX() + 0.5, cave.getY(), cave.getZ() + 0.5, 0, 0);
         level.addFreshEntity(cow);
      }

      List<EntityType<?>> kinds = List.of(EntityType.VILLAGER, EntityType.ZOMBIE, EntityType.PIGLIN, EntityType.BOAT, EntityType.SHULKER, EntityType.COW, EntityType.AXOLOTL, EntityType.ARMOR_STAND, EntityType.MINECART);
      for (int i = 0; i < 160; i++) {
         Entity entity = kinds.get(i % kinds.size()).create(level);
         entity.moveTo(center.getX() - 14 + RANDOM.nextDouble() * 6, center.getY() + 0.1, center.getZ() + 10 + RANDOM.nextDouble() * 6, 0, 0);
         level.addFreshEntity(entity);
      }
   }

   private static void scatter(ServerLevel level) {
      for (int i = 0; i < 700; i++) {
         BlockPos pos = center.offset(RANDOM.nextInt(17) - 8, RANDOM.nextInt(7), RANDOM.nextInt(17) - 8);
         BlockState state = SHAPES[RANDOM.nextInt(SHAPES.length)].defaultBlockState();
         level.setBlock(pos, Block.updateFromNeighbourShapes(state, level, pos), 2);
      }
   }

   static void change(ServerLevel level) {
      SelfTest.expect("sand fell", !level.getBlockState(center.offset(-20, 8, -20)).is(Blocks.SAND) && level.getBlockState(center.offset(-20, 0, -20)).is(Blocks.SAND), "");
      SelfTest.expect("torch light", level.getBrightness(LightLayer.BLOCK, center.offset(14, 1, 13)) == 13 && level.getBrightness(LightLayer.BLOCK, center.offset(17, 5, 17)) == 2, "");
      SelfTest.expect("no sky in room", level.getBrightness(LightLayer.SKY, center.offset(15, 3, 15)) == 0, "");
      level.setBlock(center.offset(15, 6, 15), Blocks.AIR.defaultBlockState(), 3);
      level.removeBlock(center.offset(20, 0, 0), false);
      level.setBlock(center.offset(-20, 0, 8), Blocks.COMPOSTER.defaultBlockState(), 3);
      level.removeBlock(center.offset(13, 1, 13), false);
      scatter(level);
   }

   static void check(ServerLevel level, String when) throws ReflectiveOperationException {
      boolean changed = !when.equals("first");
      blocks(level, when);
      entities(level, when);
      points(level, when);
      growing(level, when);
      chunks(level, when);
      skySources(level, when);
      if (!changed) {
         biomes(level);
      }

      if (changed) {
         SelfTest.expect("torch removed", level.getBrightness(LightLayer.BLOCK, center.offset(14, 1, 13)) == 0, "");
         SelfTest.expect("sky through hole", level.getBrightness(LightLayer.SKY, center.offset(15, 3, 15)) == 15, "");
      }

      int busy = 0;
      int sees = 0;
      List<Villager> villagers = level.getEntitiesOfClass(Villager.class, new AABB(center).inflate(60));
      for (Villager villager : villagers) {
         busy += villager.getBrain().getRunningBehaviors().size();
         List<?> near = villager.getBrain().getMemory(MemoryModuleType.NEAREST_LIVING_ENTITIES).orElse(List.of());
         sees += near.isEmpty() ? 0 : 1;
      }

      SelfTest.expect("villagers think (" + when + ")", !villagers.isEmpty() && busy > 0 && sees > 0, villagers.size() + " villagers, " + busy + " running behaviors");
   }

   private static AABB box(double reach) {
      double x = center.getX() + (RANDOM.nextDouble() - 0.5) * 18;
      double y = center.getY() - 2 + RANDOM.nextDouble() * 10;
      double z = center.getZ() + (RANDOM.nextDouble() - 0.5) * 18;
      return new AABB(x, y, z, x + RANDOM.nextDouble() * reach, y + RANDOM.nextDouble() * reach, z + RANDOM.nextDouble() * reach);
   }

   private static void blocks(ServerLevel level, String when) {
      int wrong = 0;
      int found = 0;
      String first = "";

      for (int i = 0; i < 4000; i++) {
         AABB box = box(i % 10 == 0 ? 6 : 2);
         List<String> fast = new ArrayList<>();
         for (VoxelShape shape : level.getBlockCollisions(null, box)) {
            fast.add(shape.toAabbs().toString());
         }

         List<String> slow = new ArrayList<>();
         VoxelShape wanted = Shapes.create(box);
         BlockPos from = BlockPos.containing(box.minX - 1.0E-7, box.minY - 1.0E-7, box.minZ - 1.0E-7).offset(-1, -1, -1);
         BlockPos to = BlockPos.containing(box.maxX + 1.0E-7, box.maxY + 1.0E-7, box.maxZ + 1.0E-7).offset(1, 1, 1);
         for (BlockPos pos : BlockPos.betweenClosed(from, to)) {
            VoxelShape shape = level.getBlockState(pos).getCollisionShape(level, pos, CollisionContext.empty()).move(pos.getX(), pos.getY(), pos.getZ());
            if (Shapes.joinIsNotEmpty(shape, wanted, BooleanOp.AND)) {
               slow.add(shape.toAabbs().toString());
            }
         }

         found += slow.size();
         if (!fast.equals(slow)) {
            wrong++;
            if (first.isEmpty()) {
               first = " first: " + box + " fast=" + fast + " slow=" + slow;
            }
         }
      }

      SelfTest.expect("block collisions (" + when + ")", wrong == 0 && found > 0, wrong + " of 4000 wrong, " + found + " shapes" + first);
   }

   private static void entities(ServerLevel level, String when) {
      List<Entity> all = new ArrayList<>();
      level.getAllEntities().forEach(all::add);
      int wrong = 0;
      int wrongKind = 0;
      int wrongSolid = 0;
      int wrongPush = 0;
      int solids = 0;

      for (Entity source : all) {
         AABB box = source.getBoundingBox().inflate(RANDOM.nextDouble() * 3);
         wrong += same(level.getEntities(source, box), all, e -> e != source && !e.isSpectator() && e.getBoundingBox().intersects(box));
         wrongKind += same(level.getEntitiesOfClass(Zombie.class, box), all, e -> e instanceof Zombie && e.getBoundingBox().intersects(box));
         Predicate<Entity> pushable = EntitySelector.pushableBy(source);
         wrongPush += same(level.getEntities(source, box, pushable), all, e -> e != source && pushable.test(e) && e.getBoundingBox().intersects(box));
         AABB reach = box.inflate(1.0E-7);
         List<String> slow = all.stream()
            .filter(e -> e != source && !e.isSpectator() && source.canCollideWith(e) && e.getBoundingBox().intersects(reach))
            .map(e -> Shapes.create(e.getBoundingBox()).toAabbs().toString()).sorted().toList();
         List<String> fast = level.getEntityCollisions(source, box).stream().map(s -> s.toAabbs().toString()).sorted().toList();
         solids += slow.size();
         wrongSolid += fast.equals(slow) ? 0 : 1;
      }

      SelfTest.expect("entity search (" + when + ")", wrong + wrongKind + wrongPush == 0, wrong + "/" + wrongKind + "/" + wrongPush + " wrong for " + all.size() + " entities");
      SelfTest.expect("solid mobs (" + when + ")", wrongSolid == 0 && solids > 0, wrongSolid + " wrong, " + solids + " solid boxes");
   }

   private static int same(List<? extends Entity> fast, List<Entity> all, Predicate<Entity> wanted) {
      Set<Entity> slow = all.stream().filter(wanted).collect(Collectors.toSet());
      return slow.size() == fast.size() && slow.equals(new HashSet<>(fast)) ? 0 : 1;
   }

   private static void points(ServerLevel level, String when) {
      int distance = 26;
      Set<BlockPos> slow = new HashSet<>();
      for (BlockPos pos : BlockPos.betweenClosed(center.offset(-distance, -8, -distance), center.offset(distance, 20, distance))) {
         if (PoiTypes.forState(level.getBlockState(pos)).isPresent()) {
            slow.add(pos.immutable());
         }
      }

      Set<BlockPos> fast = level.getPoiManager().getInSquare(type -> true, center, distance, PoiManager.Occupancy.ANY)
         .map(point -> point.getPos()).filter(pos -> pos.getY() >= center.getY() - 8 && pos.getY() <= center.getY() + 20).collect(Collectors.toSet());
      SelfTest.expect("points of interest (" + when + ")", fast.equals(slow) && slow.size() >= 3, fast.size() + " found, " + slow.size() + " expected");
   }

   private static void growing(ServerLevel level, String when) {
      int wrong = 0;
      int growing = 0;
      int wrongList = 0;
      for (int x = -2; x <= 2; x++) {
         for (int z = -2; z <= 2; z++) {
            LevelChunk chunk = level.getChunk((center.getX() >> 4) + x, (center.getZ() >> 4) + z);
            for (var section : chunk.getSections()) {
               boolean slow = section.getStates().maybeHas(s -> s.isRandomlyTicking() || s.getFluidState().isRandomlyTicking()) && counts(section);
               growing += slow ? 1 : 0;
               wrong += section.isRandomlyTicking() == slow ? 0 : 1;
            }

            if (chunk instanceof dev.uranium.world.GrowingSections.Chunk listed) {
               for (int i = 0; i < chunk.getSections().length; i++) {
                  wrongList += listed.uranium$growingSections().isGrowing(i) == chunk.getSection(i).isRandomlyTicking() ? 0 : 1;
               }
            }
         }
      }

      SelfTest.expect("growing sections (" + when + ")", wrongList == 0 && growing > 0, wrongList + " differ from the section, " + wrong + " sections differ from their blocks, " + growing + " growing");
   }

   private static boolean counts(net.minecraft.world.level.chunk.LevelChunkSection section) {
      for (int i = 0; i < 4096; i++) {
         BlockState state = section.getBlockState(i & 15, i >> 8, i >> 4 & 15);
         if (state.isRandomlyTicking() || state.getFluidState().isRandomlyTicking()) {
            return true;
         }
      }

      return false;
   }

   private static void chunks(ServerLevel level, String when) {
      int wrong = 0;
      for (int i = 0; i < 5000; i++) {
         int x = (center.getX() >> 4) + RANDOM.nextInt(9) - 4;
         int z = (center.getZ() >> 4) + RANDOM.nextInt(9) - 4;
         LevelChunk now = level.getChunkSource().getChunkNow(x, z);
         if (now != null && (now.getPos().x != x || now.getPos().z != z || level.getChunkSource().getChunk(x, z, ChunkStatus.FULL, false) != now)) {
            wrong++;
         }
      }

      LevelChunk far = level.getChunkSource().getChunkNow(100000, 100000);
      SelfTest.expect("chunk search (" + when + ")", wrong == 0 && far == null, wrong + " of 5000 wrong");
      LevelChunk chunk = level.getChunkAt(center);
      SelfTest.expect("chunk heights", chunk.getMinBuildHeight() == level.getMinBuildHeight() && chunk.getHeight() == level.getHeight() && chunk.getMaxBuildHeight() == level.getMaxBuildHeight(), "");
   }

   private static void skySources(ServerLevel level, String when) {
      int wrong = 0;
      int count = 0;
      for (int chunkX = -5; chunkX <= 5; chunkX++) {
         for (int chunkZ = -5; chunkZ <= 5; chunkZ++) {
            LevelChunk chunk = level.getChunk((center.getX() >> 4) + chunkX, (center.getZ() >> 4) + chunkZ);
            ChunkSkyLightSources fast = new ChunkSkyLightSources(level);
            fast.fillFrom(chunk);
            for (int i = 0; i < 256; i++) {
               int y = level.getMaxBuildHeight();
               BlockPos above = new BlockPos(chunk.getPos().getBlockX(i & 15), y, chunk.getPos().getBlockZ(i >> 4));
               while (y > level.getMinBuildHeight() - 1 && !covered(chunk, above.atY(y), above.atY(y - 1))) {
                  y--;
               }

               count++;
               int slow = y == level.getMinBuildHeight() - 1 ? Integer.MIN_VALUE : y;
               wrong += fast.getLowestSourceY(i & 15, i >> 4) == slow ? 0 : 1;
            }
         }
      }

      SelfTest.expect("sky sources (" + when + ")", wrong == 0, wrong + " of " + count + " columns wrong");
   }

   private static boolean covered(LevelChunk chunk, BlockPos above, BlockPos below) {
      BlockState upper = chunk.getBlockState(above);
      BlockState lower = chunk.getBlockState(below);
      return lower.getLightBlock(chunk, below) != 0
         || Shapes.faceShapeOccludes(
            LightEngine.getOcclusionShape(chunk, above, upper, Direction.DOWN), LightEngine.getOcclusionShape(chunk, below, lower, Direction.UP)
         );
   }

   private static void biomes(ServerLevel level) throws ReflectiveOperationException {
      Climate.ParameterList<net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome>> list = level.registryAccess()
         .registryOrThrow(net.minecraft.core.registries.Registries.MULTI_NOISE_BIOME_SOURCE_PARAMETER_LIST)
         .getOrThrow(net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterLists.OVERWORLD).parameters();
      List<Climate.TargetPoint> targets = new ArrayList<>();
      long[] at = new long[6];
      for (int i = 0; i < 200000; i++) {
         for (int j = 0; j < 6; j++) {
            at[j] = i % 50 == 0 ? RANDOM.nextInt(24000) - 12000 : at[j] + RANDOM.nextInt(400) - 200;
         }
         targets.add(new Climate.TargetPoint(at[0], at[1], at[2], at[3], at[4], at[5]));
      }

      // a second list whose own tree is asked directly, so nothing of Uranium is involved
      Climate.RTree<net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome>> tree = Climate.RTree.create(list.values());
      int wrong = 0;
      for (Climate.TargetPoint target : targets) {
         wrong += list.findValue(target) == tree.search(target, Climate.RTree.Node::distance) ? 0 : 1;
      }

      SelfTest.expect("biome search", wrong == 0, wrong + " of " + targets.size() + " wrong");
      time("biome search", () -> {
         int n = 0;
         for (Climate.TargetPoint target : targets) {
            n += list.findValue(target).isBound() ? 1 : 0;
         }
         return n;
      });
   }

   static void speed(ServerLevel level) {
      List<AABB> boxes = new ArrayList<>();
      for (int i = 0; i < 2000; i++) {
         boxes.add(box(2));
      }

      time("block collisions", () -> {
         int n = 0;
         for (AABB box : boxes) {
            for (VoxelShape shape : level.getBlockCollisions(null, box)) {
               n++;
            }
         }
         return n;
      });
      List<AABB> ground = new ArrayList<>();
      for (int i = 0; i < 2000; i++) {
         int x = center.getX() + RANDOM.nextInt(96) - 48;
         int z = center.getZ() + RANDOM.nextInt(96) - 48;
         int y = level.getChunk(x >> 4, z >> 4).getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR, x & 15, z & 15) + 1;
         y = y > 190 ? 63 : y;
         ground.add(new AABB(x + 0.2, y - 0.1, z + 0.2, x + 0.8, y + 1.7, z + 0.8));
      }

      time("block collisions on natural ground", () -> {
         int n = 0;
         for (AABB box : ground) {
            for (VoxelShape shape : level.getBlockCollisions(null, box)) {
               n++;
            }
         }
         return n;
      });
      List<Entity> crowd = level.getEntities((Entity)null, new AABB(center).inflate(60), e -> !(e instanceof ItemEntity));
      time("sky sources", () -> {
         ChunkSkyLightSources sources = new ChunkSkyLightSources(level);
         for (int x = -5; x <= 5; x++) {
            for (int z = -5; z <= 5; z++) {
               sources.fillFrom(level.getChunk((center.getX() >> 4) + x, (center.getZ() >> 4) + z));
            }
         }
         return sources.getHighestLowestSourceY();
      });
      time("entity search", () -> {
         int n = 0;
         for (int i = 0; i < 10; i++) {
            for (Entity e : crowd) {
               n += level.getEntities(e, e.getBoundingBox().inflate(1)).size();
            }
         }
         return n;
      });
      time("solid mobs", () -> {
         int n = 0;
         for (int i = 0; i < 10; i++) {
            for (Entity e : crowd) {
               n += level.getEntityCollisions(e, e.getBoundingBox().inflate(1)).size();
            }
         }
         return n;
      });
      time("points of interest", () -> {
         int n = 0;
         for (int i = 0; i < 200; i++) {
            n += level.getPoiManager().getInRange(t -> true, center, 48, PoiManager.Occupancy.ANY).count();
         }
         return n;
      });
   }

   private static void time(String what, java.util.function.IntSupplier work) {
      long best = Long.MAX_VALUE;
      int answer = 0;
      for (int i = 0; i < 20; i++) {
         long start = System.nanoTime();
         answer = work.getAsInt();
         best = Math.min(best, System.nanoTime() - start);
      }

      SelfTest.LINES.add("TIME " + what + " " + best / 1000 + " us (" + answer + ")");
   }
}
