package dev.uranium.selftest;

import dev.uranium.client.entity.StillLid;
import dev.uranium.distant.BiomeBlend;
import dev.uranium.distant.LandTile;
import dev.uranium.thread.OneByOne;
import java.util.concurrent.Executor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.thread.ProcessorMailbox;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;

/** What came from later versions of Uranium. */
final class LaterChecks {
   static void check(Minecraft game) throws ReflectiveOperationException {
      closing();
      chest(game);
      blend(game);
      var room = Class.forName("dev.uranium.client.distant.LandWorkers").getDeclaredMethod("room", int.class, long.class, long.class);
      room.setAccessible(true);
      SelfTest.expect("land leaves memory alone", (int)room.invoke(null, 8, 81L, 100L) == 8 && (int)room.invoke(null, 8, 85L, 100L) == 1 && (int)room.invoke(null, 8, 95L, 100L) == 0, "");
   }

   /** Like a server that has stopped: everything runs at once. */
   private static int run(Executor executor) {
      int[] done = new int[1];
      ProcessorMailbox<Runnable> mailbox = ProcessorMailbox.create(executor, "selftest");

      try {
         mailbox.tell(() -> {
            for (int i = 0; i < 200000; i++) {
               mailbox.tell(() -> done[0]++);
            }
         });
      } catch (StackOverflowError e) {
         return -1;
      }

      return done[0];
   }

   private static void closing() {
      int before = run(Runnable::run);
      int now = run(new OneByOne(Runnable::run));
      SelfTest.expect("closing with much left to load", now == 200000, now + " of 200000 done, the game alone " + before);
   }

   private static void chest(Minecraft game) {
      ChestBlockEntity chest = new ChestBlockEntity(BlockPos.ZERO, Blocks.CHEST.defaultBlockState());
      StillLid lid = (StillLid)chest;
      boolean first = lid.uranium$isStill();
      chest.triggerEvent(1, 1);
      boolean opening = lid.uranium$isStill();
      ChestBlockEntity.lidAnimateTick(game.level, BlockPos.ZERO, chest.getBlockState(), chest);
      chest.triggerEvent(1, 0);
      int ticks = 0;

      while (!lid.uranium$isStill() && ticks < 50) {
         ChestBlockEntity.lidAnimateTick(game.level, BlockPos.ZERO, chest.getBlockState(), chest);
         ticks++;
      }

      SelfTest.expect("closed chests", first && !opening && ticks > 1 && ticks < 50 && chest.getOpenNess(0.0F) == 0.0F && chest.getOpenNess(1.0F) == 0.0F, "still after " + ticks + " ticks");
   }

   /** Compared with the way the game mixes them. */
   @SuppressWarnings("unchecked")
   private static void blend(Minecraft game) throws ReflectiveOperationException {
      var biomes = game.level.registryAccess().registryOrThrow(Registries.BIOME);
      Holder<Biome> desert = biomes.getHolderOrThrow(Biomes.DESERT);
      Holder<Biome> jungle = biomes.getHolderOrThrow(Biomes.JUNGLE);
      LandTile tile = new LandTile(0, 3, -2);
      var field = LandTile.class.getDeclaredField("biome");
      field.setAccessible(true);
      Holder<Biome>[] all = (Holder<Biome>[])field.get(tile);

      for (int i = 0; i < all.length; i++) {
         all[i] = i / 34 + i % 34 / 2 < 24 ? desert : jungle;
      }

      BiomeBlend blend = BiomeBlend.of(tile, 2);
      int wrong = 0;
      int mixed = 0;

      for (int x = 2; x < 30; x++) {
         for (int z = 2; z < 30; z++) {
            int[] sum = new int[3];
            boolean both = false;

            for (int dx = -2; dx <= 2; dx++) {
               for (int dz = -2; dz <= 2; dz++) {
                  Holder<Biome> biome = all[LandTile.index(x + dx, z + dz)];
                  both |= biome != all[LandTile.index(x, z)];
                  int color = BiomeColors.GRASS_COLOR_RESOLVER.getColor(biome.value(), tile.blockX(x + dx), tile.blockZ(z + dz));
                  sum[0] += color >> 16 & 0xFF;
                  sum[1] += color >> 8 & 0xFF;
                  sum[2] += color & 0xFF;
               }
            }

            boolean is = blend.isMixed(tile.blockX(x), tile.blockZ(z));
            mixed += is ? 1 : 0;
            wrong += is != both ? 1 : 0;
            int right = 0xFF000000 | sum[0] / 25 << 16 | sum[1] / 25 << 8 | sum[2] / 25;
            wrong += is && blend.color(BiomeColors.GRASS_COLOR_RESOLVER, tile.blockX(x), tile.blockZ(z)) != right ? 1 : 0;
         }
      }

      java.util.Arrays.fill(all, desert);
      SelfTest.expect("biomes go over into each other", wrong == 0 && mixed > 50 && BiomeBlend.of(tile, 2) == null && BiomeBlend.of(tile, 0) == null, wrong + " wrong, " + mixed + " mixed");
   }
   /** Every item, with and without something special, compared with what the game writes. */
   static void items(net.minecraft.server.level.ServerLevel level) {
      var registries = level.registryAccess();
      var ops = registries.createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE);
      int wrong = 0;
      int all = 0;
      long mine = 0L;
      long games = 0L;

      for (int round = 0; round < 6; round++) {
         for (var item : net.minecraft.core.registries.BuiltInRegistries.ITEM) {
            var stack = new net.minecraft.world.item.ItemStack(item, 1 + (all * 7 & 63));
            if (stack.isEmpty()) {
               continue;
            }

            if (round == 2) {
               stack.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("x"));
            }

            var slot = new net.minecraft.nbt.CompoundTag();
            slot.putByte("Slot", (byte)(all & 63));
            long start = System.nanoTime();
            var fast = stack.save(registries, slot);
            long middle = System.nanoTime();
            var slow = net.minecraft.world.item.ItemStack.CODEC.encode(stack, ops, slot).getOrThrow();
            games += round > 3 ? System.nanoTime() - middle : 0L;
            mine += round > 3 ? middle - start : 0L;
            var alone = stack.save(registries);
            wrong += fast.equals(slow) && slot.size() == 1 && alone.equals(net.minecraft.world.item.ItemStack.CODEC.encodeStart(ops, stack).getOrThrow()) ? 0 : 1;
            all++;
         }
      }

      SelfTest.expect("saved items", wrong == 0 && all > 6000, wrong + " of " + all + " wrong, ns each " + mine * 3 / all + ", the game's way " + games * 3 / all);
   }

   /** Far trees, compared with those that the world has really grown there. */
   static void trees(net.minecraft.server.level.ServerLevel level) throws ReflectiveOperationException {
      var plants = new dev.uranium.distant.LandPlants(level, level.getChunkSource().getGenerator());
      var source = new dev.uranium.distant.LandSource(level, plants);
      var crowns = LandTile.class.getDeclaredField("crown");
      crowns.setAccessible(true);

      for (int size = 0; size <= 2; size++) {
         int step = 1 << size;
         int wide = 32 * step;
         int real = 0;
         int found = 0;
         int tooMany = 0;
         int byLuck = 0;
         var instead = new java.util.TreeMap<String, Integer>();
         int pieces = 0;
         long nanos = 0L;
         long growing = 0L;

         for (int tileX = -128 / wide; tileX < 128 / wide; tileX++) {
            for (int tileZ = -128 / wide; tileZ < 128 / wide; tileZ++) {
               LandTile tile = new LandTile(size, tileX, tileZ);
               long start = System.nanoTime();
               source.fill(tile);
               nanos += System.nanoTime() - start;
               start = System.nanoTime();
               plants.grow(tile);
               growing += System.nanoTime() - start;
               pieces++;
               short[] crown = (short[])crowns.get(tile);

               for (int x = 0; x < 32; x++) {
                  for (int z = 0; z < 32; z++) {
                     int is = crown[LandTile.index(x, z)];
                     int here = treeTop(level, tile.x + x * step, tile.z + z * step, step);
                     real += here == LandTile.NONE ? 0 : 1;
                     found += here != LandTile.NONE && is != LandTile.NONE && Math.abs(is - here) <= 3 ? 1 : 0;
                     if (here == LandTile.NONE && is != LandTile.NONE) {
                        tooMany++;
                        int blockX = tile.x + x * step;
                        int blockZ = tile.z + z * step;
                        BlockPos top = level.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, new BlockPos(blockX, 0, blockZ)).below();
                        instead.merge(level.getBlockState(top).getBlock() + (tile.leaves(x, z) == null ? "" : " for " + tile.leaves(x, z).getBlock()) + " in " + tile.biome(x, z).unwrapKey().get().location().getPath(), 1, Integer::sum);
                     }

                     int other = crown[LandTile.index(x ^ 16, z ^ 16)];
                     byLuck += here != LandTile.NONE && other != LandTile.NONE && Math.abs(other - here) <= 3 ? 1 : 0;
                  }
               }
            }
         }

         SelfTest.expect("far trees of level " + size, real > 100 && found * 10 > real * 6 && found > 3 * byLuck,
            found * 100 / Math.max(1, real) + " % of " + real + " where they are, by luck " + byLuck * 100 / Math.max(1, real) + " %, too many " + tooMany * 100 / Math.max(1, real) + " %, " + nanos / 10000L / pieces / 100.0 + " ms each, trees " + growing / 10000L / pieces / 100.0 + ", instead " + instead.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit(8).toList());
      }
   }

   private static int treeTop(net.minecraft.server.level.ServerLevel level, int fromX, int fromZ, int step) {
      int covered = 0;
      int sum = 0;

      for (int x = fromX; x < fromX + step; x++) {
         for (int z = fromZ; z < fromZ + step; z++) {
            BlockPos top = level.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, new BlockPos(x, 0, z)).below();
            var block = level.getBlockState(top);
            boolean is = block.is(net.minecraft.tags.BlockTags.LEAVES) || block.is(net.minecraft.tags.BlockTags.LOGS);
            covered += is ? 1 : 0;
            sum += is ? top.getY() : 0;
         }
      }

      return covered * 2 <= step * step ? LandTile.NONE : sum / covered;
   }
}
