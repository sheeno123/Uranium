package dev.uranium.selftest;

import dev.uranium.client.distant.DistantLand;
import dev.uranium.client.distant.LandPatch;
import dev.uranium.client.look.Look;
import dev.uranium.distant.LandColors;
import dev.uranium.distant.LandPlants;
import dev.uranium.distant.LandSource;
import dev.uranium.distant.LandTile;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HugeMushroomBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

final class LandChecks {
   static final int END = 1680;
   private static long started;
   private static int frames;

   private static Object make(String name, Object... from) throws ReflectiveOperationException {
      var made = Class.forName("dev.uranium.client.distant." + name).getDeclaredConstructors()[0];
      made.setAccessible(true);
      return made.newInstance(from);
   }

   /** Those that touch another one on the north side look like the inside there. */
   private static void mushrooms(Minecraft game) throws Exception {
      Object paints = make("LandPaints");
      Object palette = make("BlockPalette", paints);
      var painter = palette.getClass().getDeclaredMethod("forOneThread");
      painter.setAccessible(true);
      LandColors colors = (LandColors)painter.invoke(palette);
      var biome = game.level.getBiome(net.minecraft.core.BlockPos.ZERO);

      for (var block : new net.minecraft.world.level.block.Block[]{Blocks.RED_MUSHROOM_BLOCK, Blocks.BROWN_MUSHROOM_BLOCK, Blocks.MUSHROOM_STEM}) {
         BlockState whole = block.defaultBlockState();
         BlockState touching = whole.setValue(HugeMushroomBlock.NORTH, false).setValue(HugeMushroomBlock.UP, false);
         SelfTest.expect("mushrooms are red outside", colors.side(touching, biome, 0, 0) == colors.side(whole, biome, 0, 0) && colors.top(touching, biome, 0, 0) == colors.top(whole, biome, 0, 0), block.toString());
      }

      ((AutoCloseable)paints).close();
   }
   /** The game's own answer is slow, so only every seventh column is asked for. */
   static void heights(ServerLevel level) {
      var generator = level.getChunkSource().getGenerator();
      var random = level.getChunkSource().randomState();
      LandSource source = new LandSource(level, new LandPlants(level, generator));
      int asked = 0;
      int near = 0;
      int worst = 0;
      long mine = 0L;
      long games = 0L;

      for (int[] place : new int[][]{{0, 40, 40}, {0, -90, 12}, {1, 60, -70}, {3, 20, 9}, {5, -7, 6}}) {
         LandTile tile = new LandTile(place[0], place[1], place[2]);
         long start = System.nanoTime();
         source.fill(tile);
         mine += System.nanoTime() - start;

         for (int i = 0; i < 1024; i += 7) {
            int x = i / 32;
            int z = i % 32;
            start = System.nanoTime();
            int right = generator.getBaseHeight(tile.blockX(x), tile.blockZ(z), Heightmap.Types.OCEAN_FLOOR_WG, level, random) - 1;
            games += System.nanoTime() - start;
            int wrong = Math.abs(tile.ground(x, z) - right);
            asked++;
            near += wrong <= 1 ? 1 : 0;
            worst = Math.max(worst, wrong);
         }
      }

      SelfTest.expect("distant heights", near >= asked * 0.95, near + " of " + asked + " right, worst " + worst);
      SelfTest.LINES.add("INFO distant land ms for a tile " + mine / 5000000L + ", the game's way " + games / 1000000L * 1024 / asked);
      int same = 0;
      int blocks = 0;
      LandTile tile = new LandTile(0, level.getSharedSpawnPos().getX() >> 5, level.getSharedSpawnPos().getZ() >> 5);
      source.fill(tile);

      for (int i = 0; i < 1024; i++) {
         int x = tile.blockX(i / 32);
         int z = tile.blockZ(i % 32);
         BlockState real = level.getBlockState(new net.minecraft.core.BlockPos(x, tile.ground(i / 32, i % 32), z));
         blocks++;
         same += real.getBlock() == tile.top(i / 32, i % 32).getBlock() ? 1 : 0;
      }

      SelfTest.LINES.add("INFO distant top blocks like the real ones " + same + " of " + blocks);
   }

   static void step(Minecraft game, int now) {
      var server = game.getSingleplayerServer();
      switch (now) {
         case 500 -> {
            if (!Boolean.getBoolean("selftest.look")) {
               server.execute(() -> SelfTest.guard("distant heights", () -> heights(server.overworld())));
            }
         }
         case 510 -> {
            SelfTest.guard("mushrooms are red outside", () -> mushrooms(game));
            server.execute(() -> server.overworld().setDayTime(3000L));
            game.options.hideGui = true;
            game.player.getAbilities().flying = true;
            look(game, 150.0, 200.0F, 12.0F);
         }
         case 540, 1340 -> measure();
         case 580 -> SelfTest.LINES.add("INFO fps without distant land " + fps());
         case 582 -> {
            SelfTest.picture = "5-land-off.png";
            started = System.nanoTime();
         }
         case 583 -> {
            // the number is the count, and the last digit the place
            java.util.Map<Object, String> pack = new java.util.HashMap<>(java.util.Map.of("VERTEX", "in vec3 iris_Normal;\nin vec3 iris_Position;\nvoid main() {\n    light = iris_Normal + iris_Position;\n}", "FRAGMENT", "#version 330 core\n#extension GL_ARB_one : enable\nvoid main(void) {\n    color = texture(gtexture, uv) + texture ( tex , uv, 0.5) + texture(normals, uv);\n}"));
      dev.uranium.client.distant.PackLand.leaveHole(pack, false);
      SelfTest.expect("shaders get a hole for real chunks", pack.get("VERTEX").contains("in vec3 iris_Normal;\nvec3 uranium_iris_Normal;\nin vec3 iris_Position;\nvec3 uranium_iris_Position;\nvoid uranium_main() {\n    light = uranium_iris_Normal + uranium_iris_Position;") && pack.get("VERTEX").contains("uranium_iris_Position = iris_Position;") && pack.get("VERTEX").contains("uranium_iris_Position = vec3(vec4(position, 1.0));") && !pack.get("VERTEX").contains("uranium_iris_UV0") && pack.get("VERTEX").split("in vec3 iris_Normal;", -1).length == 2 && pack.get("FRAGMENT").startsWith("#version 330 core\n#extension GL_ARB_one : enable\nuniform sampler2D uranium_Atlas;") && pack.get("FRAGMENT").contains("void uranium_main() {\n    color = uranium_texture(gtexture, uv) + uranium_texture(tex, uv, 0.5) + texture(normals, uv);") && pack.get("FRAGMENT").split("uniform vec3 uranium_Center;", -1).length == 2 && pack.get("FRAGMENT").contains("discard"), pack.get("FRAGMENT"));
      java.util.Map<Object, String> more = new java.util.HashMap<>(java.util.Map.of("VERTEX", "void main() {}", "GEOMETRY", "void main() {}"));
      dev.uranium.client.distant.PackLand.leaveHole(more, true);
      SelfTest.expect("shaders with more stages stay as they are", more.get("VERTEX").equals("void main() {}"), more.toString());
      SelfTest.expect("land takes blocks with holes when solid ones have more stages", dev.uranium.client.distant.PackLand.isForLand("terrain_cutout") && dev.uranium.client.distant.PackLand.isForLand("terrain_solid") && !dev.uranium.client.distant.PackLand.isForLand("terrain_cutout"), "");
      SelfTest.expect("real chunks end in a circle", dev.uranium.client.distant.RealChunks.isWithin(8.0, 8.0, 7, 0, 8) && !dev.uranium.client.distant.RealChunks.isWithin(8.0, 8.0, 7, 7, 8) && dev.uranium.client.distant.RealChunks.isWithin(8.0, 8.0, -5, -5, 8), "");
      var groups = LandPatch.together(java.util.List.of(9001, 9002, 7001, 9011, 20002), one -> one % 10, one -> one);
            SelfTest.expect("land is put together", groups.toString().equals("[[9001, 7001], [9002], [9011], [20002]]"), groups.toString());
         }
         case 584 -> DistantLand.turn(true);
         case 700 -> SelfTest.picture = "6-land-early.png";
         case 1200 -> {
            SelfTest.expect("distant land is there", DistantLand.isShown() && DistantLand.missing() < 50, DistantLand.missing() + " tiles missing");
            SelfTest.picture = "7-land-high.png";
         }
         case 1210 -> look(game, 150.0, 20.0F, 5.0F);
         case 1250 -> SelfTest.picture = "8-land-back.png";
         case 1255 -> look(game, 90.0, 290.0F, 0.0F);
         case 1300 -> SelfTest.picture = "9-land-low.png";
         case 1305 -> look(game, 260.0, 110.0F, 25.0F);
         case 1339 -> SelfTest.picture = "A-land-top.png";
         case 1380 -> SelfTest.LINES.add("INFO fps with distant land " + fps());
         case 1385 -> {
            Look.turn(true);
            server.execute(() -> server.overworld().setDayTime(2000L));
            look(game, 150.0, 20.0F, 12.0F);
         }
         case 1420 -> SelfTest.picture = "C-look-lake.png";
         case 1425 -> look(game, 150.0, 200.0F, 20.0F);
         case 1455 -> SelfTest.picture = "D-look-forest.png";
         case 1456 -> measure();
         case 1490 -> SelfTest.LINES.add("INFO fps with land and shaders " + fps());
         case 1491 -> server.execute(() -> server.overworld().setDayTime(12200L));
         case 1492 -> look(game, 150.0, 60.0F, 8.0F);
         case 1520 -> SelfTest.picture = "E-look-evening.png";
         case 1521 -> server.execute(() -> server.overworld().setDayTime(18000L));
         case 1550 -> SelfTest.picture = "F-look-night.png";
         case 1556 -> {
            Look.turn(false);
            server.execute(() -> scene(server.overworld(), game.player.blockPosition()));
            game.player.moveTo(game.player.getX(), 233.0, game.player.getZ() - 6.0, 0.0F, 32.0F);
         }
         case 1600 -> SelfTest.picture = "G-scene-off.png";
         case 1606 -> Look.turn(true);
         case 1630 -> SelfTest.picture = "H-scene-on.png";
         case 1636 -> server.execute(() -> server.overworld().setDayTime(10800L));
         case 1655 -> SelfTest.picture = "I-scene-evening.png";
         case 1661 -> {
            Look.turn(false);
            game.options.hideGui = false;
            DistantLand.turn(false);
            SelfTest.picture = "B-land-gone.png";
            SelfTest.expect("distant land is gone", !DistantLand.isShown(), "");
         }
         default -> {
            if (now > 584 && now < 1200 && started != 0L && DistantLand.missing() == 0) {
               SelfTest.LINES.add("INFO distant land complete after s " + (System.nanoTime() - started) / 1000000000L);
               started = 0L;
            }
         }
      }
   }

   /** Something of each kind that has to look right: open ground, pillars, a roof and a pool. */
   private static void scene(ServerLevel level, net.minecraft.core.BlockPos middle) {
      level.setDayTime(3000L);

      for (int x = -20; x <= 20; x++) {
         for (int z = 0; z <= 40; z++) {
            boolean pool = x >= -14 && x <= -4 && z >= 8 && z <= 24;
            boolean pillar = x == 4 && z % 8 == 4;
            boolean roof = x >= 9 && x <= 16 && z >= 10 && z <= 20;
            boolean post = (x == 9 || x == 16) && (z == 10 || z == 20);
            set(level, middle, x, 217, z, Blocks.STONE);
            set(level, middle, x, 218, z, pool ? Blocks.WATER : Blocks.DIRT);
            set(level, middle, x, 219, z, pool ? Blocks.WATER : Blocks.GRASS_BLOCK);

            for (int y = 220; y < 227; y++) {
               set(level, middle, x, y, z, pillar || post && y < 225 ? Blocks.STONE_BRICKS : roof && y == 225 ? Blocks.OAK_PLANKS : Blocks.AIR);
            }
         }
      }
   }

   private static void set(ServerLevel level, net.minecraft.core.BlockPos middle, int x, int y, int z, net.minecraft.world.level.block.Block block) {
      level.setBlock(new net.minecraft.core.BlockPos(middle.getX() + x, y, middle.getZ() + z), block.defaultBlockState(), 2);
   }

   private static void look(Minecraft game, double y, float yaw, float pitch) {
      game.player.setDeltaMovement(0.0, 0.0, 0.0);
      game.player.moveTo(game.player.getX(), y, game.player.getZ(), yaw, pitch);
   }

   private static void measure() {
      frames = SelfTest.allFrames;
      since = System.nanoTime();
   }

   private static long since;

   private static long fps() {
      return Math.round((SelfTest.allFrames - frames) / ((System.nanoTime() - since) / 1.0E9));
   }
}