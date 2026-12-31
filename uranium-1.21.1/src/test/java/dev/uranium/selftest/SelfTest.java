package dev.uranium.selftest;

import dev.uranium.client.menu.page.pause.PausePage;
import dev.uranium.client.view.Fullbright;
import dev.uranium.client.view.Zoom;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.fml.common.Mod;

/** Makes a world, compares what Uranium answers with slow and simple versions of the same questions, writes selftest.txt and quits. */
@Mod("uranium_selftest")
public final class SelfTest {
   static final List<String> LINES = java.util.Collections.synchronizedList(new ArrayList<>());
   private boolean asked;
   private boolean toured;
   private int time;
   private long other;
   static String picture;
   private Tour tour;
   private static int frames;
   static int allFrames;
   private static final it.unimi.dsi.fastutil.longs.LongArrayList TIMES = new it.unimi.dsi.fastutil.longs.LongArrayList();
   private static long before;
   /** For trying one thing out: skips the menus and everything before it. */
   private static final boolean ONLY_LAND = Boolean.getBoolean("selftest.land");
   private static long since;

   public SelfTest() {
      NeoForge.EVENT_BUS.addListener(this::tick);
      NeoForge.EVENT_BUS.addListener(SelfTest::drawn);
   }

   private static void drawn(RenderFrameEvent.Post event) {
      TIMES.add(System.nanoTime() - before);
      before = System.nanoTime();
      allFrames++;
      frames++;
      if (picture != null) {
         Minecraft game = Minecraft.getInstance();
         String name = picture;
         picture = null;
         Screenshot.grab(game.gameDirectory, name, game.getMainRenderTarget(), message -> {
         });
      }
   }

   private void tick(ClientTickEvent.Post event) {
      Minecraft game = Minecraft.getInstance();
      if (this.tour != null) {
         if (this.tour.goOn()) {
            return;
         }

         this.tour = null;
         if (this.time > 0 && game.level != null) {
            expect("back to the game", true, "");
            guard("leave", PausePage::leaveWorld);
            this.tour = Tour.worlds();
            return;
         } else if (this.time > 0) {
            guard("write", () -> Files.write(Path.of("selftest.txt"), LINES));
            game.stop();
            return;
         }
      }

      if (Boolean.getBoolean("selftest.taskbar")) {
         if (game.getOverlay() == null) {
            this.taskbar(game, this.time++);
         }

         return;
      }

      if (Boolean.getBoolean("selftest.fullscreen")) {
         if (game.getOverlay() == null) {
            this.fullscreen(game, this.time++);
         }

         return;
      }

      if (!this.asked && game.level == null && game.screen != null && game.getOverlay() == null) {
         if (Boolean.getBoolean("selftest.audit")) {
            // loads every class a mod patches, so all patches that do not fit show up at once
            var bad = new java.util.TreeSet<String>();
            guard("audit", () -> {
               int loaded = 0;
               Object processor = field(org.spongepowered.asm.mixin.MixinEnvironment.getCurrentEnvironment().getActiveTransformer(), "processor");
               for (Object config : new java.util.ArrayList<>((java.util.List<?>)field(processor, "configs"))) {
                  for (String target : ((org.spongepowered.asm.mixin.extensibility.IMixinConfig)config).getTargets()) {
                     try {
                        Class.forName(target.replace('/', '.'), false, SelfTest.class.getClassLoader());
                        loaded++;
                     } catch (ClassNotFoundException | NoClassDefFoundError missing) {
                        // for a mod that is not here
                     } catch (Throwable problem) {
                        Throwable cause = problem;
                        while (cause.getCause() != null) {
                           cause = cause.getCause();
                        }

                        bad.add("FAIL " + target + " | " + cause);
                     }
                  }
               }

               bad.add("INFO audit loaded " + loaded);
            });
            guard("write", () -> Files.write(Path.of("selftest.txt"), bad));
            game.stop();
            return;
         }

         if (!this.toured && !ONLY_LAND) {
            this.toured = true;
            this.tour = Tour.outside();
            return;
         }

         this.asked = true;
         if (System.getProperty("selftest.world") != null) {
            game.createWorldOpenFlows().openWorld(System.getProperty("selftest.world"), () -> {
            });
            return;
         }

         LevelSettings settings = new LevelSettings("selftest", GameType.CREATIVE, false, Difficulty.NORMAL, true, new GameRules(), WorldDataConfiguration.DEFAULT);
         game.createWorldOpenFlows().createFreshLevel("selftest", settings, new WorldOptions(12345L, true, false), WorldPresets::createNormalWorldDimensions, game.screen);
      } else if (game.level != null && game.player != null && game.screen == null) {
         if (System.getProperty("selftest.steps") != null) {
            this.steps(game, this.time++);
            return;
         }

         if (Boolean.getBoolean("selftest.later")) {
            // only what came last, for quick tries
            if (++this.time == 200) {
               guard("later", () -> LaterChecks.check(game));
               game.getSingleplayerServer().execute(() -> guard("far trees", () -> LaterChecks.trees(game.getSingleplayerServer().overworld())));
               game.getSingleplayerServer().execute(() -> game.execute(() -> {
                  guard("write", () -> Files.write(Path.of("selftest.txt"), LINES));
                  game.stop();
               }));
            }

            return;
         }

         if (Boolean.getBoolean("selftest.rate")) {
            this.rate(game, this.time++);
            return;
         }

         this.time = ONLY_LAND && this.time == 60 ? 500 : this.time;
         if (Boolean.getBoolean("selftest.look") && this.time == 800) {
            // the shaders alone, for quick tries
            this.time = 1385;
         }

         this.step(game, this.time++);
      }
   }

   private static Object field(Object owner, String name) throws ReflectiveOperationException {
      var field = owner.getClass().getDeclaredField(name);
      field.setAccessible(true);
      return field.get(owner);
   }

   /** One setting after the other in the same place: name=value,name=value;... The speed of each is measured once the land is there. */
   private int stepNumber = -1;
   private int settled;
   private long stepBegan;
   private long stepReady;

   private void steps(Minecraft game, int now) {
      String[] all = System.getProperty("selftest.steps").split(";");
      if (now == 1) {
         game.getSingleplayerServer().execute(() -> game.getSingleplayerServer().overworld().setDayTime(4000L));
         game.getSingleplayerServer().execute(() -> game.getSingleplayerServer().getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, game.getSingleplayerServer()));
      }

      if (now < 160) {
         return;
      }

      if (this.stepNumber < 0 || this.settled >= 60 + 80) {
         if (this.stepNumber >= 0) {
            LINES.add("INFO step " + all[this.stepNumber] + ": " + Math.round(frames * 1.0E9 / (System.nanoTime() - since)) + slowest() + " | ready after " + (this.stepReady - this.stepBegan) / 1000000L + " ms | " + game.getWindow().getWidth() + " x " + game.getWindow().getHeight());
         }

         this.settled = 0;
         this.stepBegan = System.nanoTime();
         if (++this.stepNumber == all.length) {
            this.stepNumber--;
            guard("write", () -> Files.write(Path.of("selftest.txt"), LINES));
            game.stop();
            return;
         }

         for (String change : all[this.stepNumber].split(",")) {
            String[] parts = change.split("=");
            guard(change, () -> set(game, parts[0], parts.length > 1 ? parts[1] : ""));
         }
      }

      if (this.settled == 55) {
         picture = "step-" + this.stepNumber + ".png";
      }

      if (this.settled == 60) {
         this.stepReady = System.nanoTime();
         TIMES.clear();
         frames = 0;
         since = System.nanoTime();
      }

      // the time only counts while nothing is on its way
      this.settled += this.settled >= 60 || !dev.uranium.client.distant.DistantLand.isOn() || dev.uranium.client.distant.DistantLand.missing() == 0 ? 1 : 0;
   }

   private static void set(Minecraft game, String name, String value) throws Exception {
      switch (name) {
         case "clouds" -> game.options.cloudStatus().set(value.equals("off") ? net.minecraft.client.CloudStatus.OFF : value.equals("fast") ? net.minecraft.client.CloudStatus.FAST : net.minecraft.client.CloudStatus.FANCY);
         case "land" -> dev.uranium.client.distant.DistantLand.turn(value.equals("on"));
         case "range" -> dev.uranium.client.distant.Range.use(Integer.parseInt(value));
         case "chunks" -> game.options.renderDistance().set(Integer.parseInt(value));
         case "gui" -> game.options.hideGui = value.equals("off");
         case "pack" -> {
            Object config = Class.forName("net.irisshaders.iris.api.v0.IrisApi").getMethod("getInstance").invoke(null);
            config = config.getClass().getMethod("getConfig").invoke(config);
            Class.forName("net.irisshaders.iris.api.v0.IrisApiConfig").getMethod("setShadersEnabledAndApply", boolean.class).invoke(config, value.equals("on"));
         }
         case "opts" -> {
            // a prepared file with the pack's options
            Path options = Path.of("shaderpacks", System.getProperty("selftest.pack") + ".txt");
            Files.copy(Path.of("optsets", value + ".txt"), options, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            Class.forName("net.irisshaders.iris.Iris").getMethod("reload").invoke(null);
         }
         case "dim" -> {
            var server = game.getSingleplayerServer();
            var to = server.getLevel(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, server.overworld().dimension().location().withPath(value)));
            server.execute(() -> server.getPlayerList().getPlayers().get(0).teleportTo(to, 20, 150, 20, 131, 20));
         }
         case "detail" -> dev.uranium.client.distant.Detail.choose(Integer.parseInt(value));
         case "at" -> {
            // the start of a new world is a little different every time
            String[] place = value.split("/");
            game.player.getAbilities().flying = true;
            game.player.setPos(Double.parseDouble(place[0]), Double.parseDouble(place[1]), Double.parseDouble(place[2]));
            game.player.setYRot(Float.parseFloat(place[3]));
            game.player.setXRot(Float.parseFloat(place[4]));
         }
         case "run" -> {
            var server = game.getSingleplayerServer();
            server.execute(() -> server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), value));
         }
         case "leave" -> {
            // the way the server does it. Without a graphics context of its own that ends the whole game
            Thread server = new Thread(dev.uranium.client.distant.DistantLand::stop);
            server.start();
            server.join();
         }
         case "use" -> net.minecraft.client.KeyMapping.click(game.options.keyUse.getKey());
         case "escape" -> {
            game.keyboardHandler.keyPress(game.getWindow().getWindow(), 256, 0, 1, 0);
            game.keyboardHandler.keyPress(game.getWindow().getWindow(), 256, 0, 0, 0);
         }
         case "up" -> {
            game.player.getAbilities().flying = true;
            game.player.setPos(game.player.getX(), Double.parseDouble(value), game.player.getZ());
         }
         case "own" -> dev.uranium.client.look.Look.turn(value.equals("on"));
         case "look" -> {
            String[] angles = value.split("/");
            game.player.setYRot(Float.parseFloat(angles[0]));
            game.player.setXRot(Float.parseFloat(angles[1]));
         }
         default -> {
         }
      }
   }

   /** Of the frames since the last time. */
   private static String slowest() {
      TIMES.sort(null);
      int count = TIMES.size();
      String said = count == 0 ? "" : String.format(" | ms middle %.2f, 1 of 100 over %.2f, worst %.1f", TIMES.getLong(count / 2) / 1.0E6, TIMES.getLong(count - 1 - count / 100) / 1.0E6, TIMES.getLong(count - 1) / 1.0E6);
      TIMES.clear();
      return said;
   }

   /** Frames per second in a small window and in fullscreen, twice. Only when asked for, as it takes the screen. */
   private void rate(Minecraft game, int now) {
      if (Boolean.getBoolean("selftest.fly")) {
         game.player.getAbilities().flying = true;
         game.player.setPos(game.player.getX(), 160.0, game.player.getZ());
         // twenty blocks in a second at first, then standing still
         game.player.setDeltaMovement(0.0, 0.0, now < 480 ? 1.0 : 0.0);
      }

      if (Integer.getInteger("selftest.travel") != null) {
         travel(game, now);
      }

      if (now == 1 && Boolean.getBoolean("selftest.noon")) {
         game.getSingleplayerServer().execute(() -> game.getSingleplayerServer().overworld().setDayTime(4000L));
      }

      if (now == 1 && Boolean.getBoolean("selftest.crowd")) {
         game.getSingleplayerServer().execute(() -> crowd(game));
      }

      if (Boolean.getBoolean("selftest.toggle")) {
         String travel = now == 330 ? "the_nether run tp @p 0 90 0" : now == 410 ? "overworld run tp @p 40 130 40" : null;
         if (travel != null) {
            game.getSingleplayerServer().execute(() -> game.getSingleplayerServer().getPlayerList().getPlayers().get(0).setGameMode(GameType.SPECTATOR));
            game.getSingleplayerServer().execute(() -> game.getSingleplayerServer().getCommands().performPrefixedCommand(game.getSingleplayerServer().createCommandSourceStack(), "execute in minecraft:" + travel));
         } else if (now == 170 || now == 250) {
            guard("switch shaders", () -> {
               Object config = Class.forName("net.irisshaders.iris.api.v0.IrisApi").getMethod("getInstance").invoke(null);
               config = config.getClass().getMethod("getConfig").invoke(config);
               Class.forName("net.irisshaders.iris.api.v0.IrisApiConfig").getMethod("setShadersEnabledAndApply", boolean.class).invoke(config, now == 250);
            });
         }
      }

      if (now == 200 && Integer.getInteger("selftest.back") != null) {
         // away from what the player looks at, so that the last chunks in front fall out of sight
         net.minecraft.world.phys.Vec3 look = game.player.getLookAngle();
         double length = Math.hypot(look.x, look.z);
         double way = Integer.getInteger("selftest.back") / length;
         game.player.getAbilities().flying = true;
         game.player.setPos(game.player.getX() - look.x * way, game.player.getY() + Integer.getInteger("selftest.up", 6), game.player.getZ() - look.z * way);
         game.player.setDeltaMovement(0.0, 0.0, 0.0);
         game.player.setXRot(Integer.getInteger("selftest.pitch", (int)game.player.getXRot()));
      }

      if (now < 100) {
         return;
      } else if (now % 80 == 0 && now > 160) {
         LINES.add("INFO rate " + (game.getWindow().isFullscreen() ? "full " : "window ") + game.getWindow().getWidth() + " x " + game.getWindow().getHeight() + " focused " + game.isWindowActive() + " limit " + game.getWindow().getFramerateLimit() + ": " + game.getFps() + slowest() + String.format(" | tick %.2f ms", game.getSingleplayerServer().getAverageTickTimeNanos() / 1.0E6));
         picture = "rate-" + now + ".png";
         if (now == Integer.getInteger("selftest.until", 480)) {
            guard("write", () -> Files.write(Path.of("selftest.txt"), LINES));
            game.stop();
            return;
         }

         if (!Boolean.getBoolean("selftest.stay")) {
            game.options.fullscreen().set(!game.options.fullscreen().get());
         }
      }
   }

   /** So many blocks in a second for selftest.moving ticks, then standing still: whether the real chunks keep up, and come back if not. */
   private static void travel(Minecraft game, int now) {
      if (now == 100 && System.getProperty("selftest.at") != null) {
         var server = game.getSingleplayerServer();
         server.execute(() -> server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "tp @p " + System.getProperty("selftest.at")));
      } else if (now > 160) {
         // not higher: further below than the render distance Sodium draws nothing
         game.player.getAbilities().flying = true;
         game.player.setDeltaMovement(0.0, 0.0, 0.0);
         if (now < 160 + Integer.getInteger("selftest.moving", 1600)) {
            game.player.setPos(game.player.getX() + Integer.getInteger("selftest.travel") / 20.0, 150.0, game.player.getZ());
         }
      }

      if (now % 80 != 0) {
         return;
      }

      int distance = game.options.getEffectiveRenderDistance();
      int x = game.player.chunkPosition().x;
      int z = game.player.chunkPosition().z;
      int all = 0;
      int here = 0;
      int drawn = 0;
      for (int i = -distance; i <= distance; i++) {
         for (int j = -distance; j <= distance; j++) {
            if (i * i + j * j < (distance - 1) * (distance - 1)) {
               all++;
               var chunk = game.level.getChunkSource().getChunk(x + i, z + j, net.minecraft.world.level.chunk.status.ChunkStatus.FULL, false);
               if (chunk != null) {
                  here++;
                  int top = chunk.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, 8, 8);
                  drawn += game.levelRenderer.isSectionCompiled(new net.minecraft.core.BlockPos(x + i << 4, top, z + j << 4)) ? 1 : 0;
               }
            }
         }
      }

      var server = game.getSingleplayerServer();
      var player = server.getPlayerList().getPlayers().get(0);
      LINES.add(String.format("INFO travel %d at x %d server x %d | client %d drawn %d of %d | server has %d %s | land missing %d | heap %d MB",
         now, game.player.getBlockX(), player.getBlockX(), here, drawn, all, server.overworld().getChunkSource().getLoadedChunksCount(),
         server.overworld().getChunkSource().gatherStats(), dev.uranium.client.distant.DistantLand.missing(), Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory() >> 20));
   }

   /** Three hundred cows and as many chests, half of them where nobody can see them. */
   private static void crowd(Minecraft game) {
      net.minecraft.server.level.ServerLevel level = game.getSingleplayerServer().overworld();
      net.minecraft.core.BlockPos middle = game.player.blockPosition();

      for (int i = 0; i < 300; i++) {
         int x = middle.getX() - 24 + i * 7 % 48;
         int z = middle.getZ() - 24 + i * 11 % 47;
         int y = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, x, z) - (i % 2 == 0 ? 0 : 20);
         net.minecraft.core.BlockPos place = new net.minecraft.core.BlockPos(x, y, z);
         level.setBlockAndUpdate(place, net.minecraft.world.level.block.Blocks.CHEST.defaultBlockState());
         level.setBlockAndUpdate(place.above(), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
         level.setBlockAndUpdate(place.above(2), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
         net.minecraft.world.entity.animal.Cow cow = net.minecraft.world.entity.EntityType.COW.create(level);
         cow.moveTo(x + 0.5, y + 1, z + 0.5, i * 37 % 360, 0.0F);
         level.addFreshEntity(cow);
      }
   }

   /** Fullscreen, then another window in front for a while. What is on top can only be seen from outside, so somebody has to look. */
   private void taskbar(Minecraft game, int now) {
      if (now == 20) {
         game.options.fullscreen().set(true);
      } else if (now == 120) {
         org.lwjgl.glfw.GLFW.glfwDefaultWindowHints();
         org.lwjgl.glfw.GLFW.glfwWindowHint(org.lwjgl.glfw.GLFW.GLFW_CLIENT_API, org.lwjgl.glfw.GLFW.GLFW_NO_API);
         this.other = org.lwjgl.glfw.GLFW.glfwCreateWindow(500, 400, "other window", 0L, 0L);
         org.lwjgl.glfw.GLFW.glfwSetWindowPos(this.other, 200, 200);
      } else if (now == 220) {
         org.lwjgl.glfw.GLFW.glfwDestroyWindow(this.other);
         org.lwjgl.glfw.GLFW.glfwFocusWindow(game.getWindow().getWindow());
      } else if (now == 300) {
         game.options.fullscreen().set(false);
      } else if (now == 360) {
         guard("write", () -> Files.write(Path.of("selftest.txt"), LINES));
         game.stop();
      }
   }

   /** Like pulling the slider. Ticks come outside of a frame, as clicks do, and only in some frames it went wrong. */
   private static void size(Minecraft game, int now) {
      if (now >= 0 && now < 20) {
         dev.uranium.client.view.GuiSize.choose(now % 2 == 0 ? 30 : 20);
         double wanted = now % 2 == 0 ? 1.5 : 1.0;
         if (now >= 18) {
            expect("gui size " + wanted, game.getWindow().getGuiScale() == wanted, "" + game.getWindow().getGuiScale());
         }
      } else if (now == 20) {
         dev.uranium.client.view.GuiSize.choose(0);
         expect("gui size auto", game.getWindow().getGuiScale() >= 2.0, "" + game.getWindow().getGuiScale());
      }
   }
   /** Goes to fullscreen and back three times on the video settings. The screen flashes, so this only runs when asked for. */
   private void fullscreen(Minecraft game, int now) {
      size(game, now - 35);
      if (now == 20) {
         game.setScreen(new net.minecraft.client.gui.screens.options.VideoSettingsScreen(game.screen, game, game.options));
      } else if (now >= 60 && now <= 260 && now % 40 == 20) {
         game.options.fullscreen().set(!game.options.fullscreen().get());
         game.options.save();
      } else if (now >= 60 && now < 300 && now % 40 == 10) {
         int[] wide = new int[1];
         int[] tall = new int[1];
         org.lwjgl.glfw.GLFW.glfwGetWindowSize(game.getWindow().getWindow(), wide, tall);
         boolean full = game.options.fullscreen().get();
         expect("fullscreen " + now, game.getWindow().isFullscreen() == full && wide[0] == game.getWindow().getScreenWidth() && full == wide[0] > 854, full + " really " + wide[0] + " x " + tall[0] + " screen " + game.getWindow().getScreenWidth() + " picture " + game.getWindow().getWidth() + " x " + game.getWindow().getHeight() + " " + game.screen.getClass().getSimpleName());
      } else if (now == 300) {
         guard("write", () -> Files.write(Path.of("selftest.txt"), LINES));
         game.stop();
      }
   }

   private void step(Minecraft game, int now) {
      size(game, now - 428);
      var server = game.getSingleplayerServer();
      if (now >= 500) {
         LandChecks.step(game, now);
      }

      switch (now) {
         case 100 -> server.execute(() -> guard("build", () -> ServerChecks.build(server.overworld(), server.getPlayerList().getPlayers().get(0))));
         case 180 -> server.execute(() -> guard("first look", () -> ServerChecks.check(server.overworld(), "first")));
         case 200 -> server.execute(() -> guard("change", () -> ServerChecks.change(server.overworld())));
         case 260 -> server.execute(() -> guard("second look", () -> ServerChecks.check(server.overworld(), "after changes")));
         case 280 -> server.execute(() -> guard("speed", () -> ServerChecks.speed(server.overworld())));
         case 290 -> {
            frames = 0;
            since = System.nanoTime();
         }
         case 340 -> {
            LINES.add("INFO average fps " + Math.round(frames / ((System.nanoTime() - since) / 1.0E9)));
            for (int i = 0; i < 3000; i++) {
               game.level.addParticle(ParticleTypes.FLAME, game.player.getX() + Math.cos(i) * 4, game.player.getY() + i % 40 * 0.1, game.player.getZ() + Math.sin(i) * 4, 0, 0.02, 0);
            }
         }
         case 342 -> {
            guard("models", () -> ClientChecks.models(game));
            guard("sight", () -> ClientChecks.sight(game));
            guard("later", () -> LaterChecks.check(game));
            game.getSingleplayerServer().execute(() -> guard("far trees", () -> LaterChecks.trees(game.getSingleplayerServer().overworld())));
            game.getSingleplayerServer().execute(() -> guard("saved items", () -> LaterChecks.items(game.getSingleplayerServer().overworld())));
         }
         case 350 -> picture = "1-normal.png";
         case 351 -> Zoom.KEY.setDown(true);
         case 385 -> {
            expect("zoom", Zoom.times() > 1.5, "times=" + Zoom.times());
            picture = "2-zoom.png";
            
         }
         case 390 -> Zoom.KEY.setDown(false);
         case 425 -> {
            expect("zoom released", Zoom.times() < 1.01, "times=" + Zoom.times());
            LINES.add("INFO particles alive " + game.particleEngine.countParticles());
            server.execute(() -> server.overworld().setDayTime(18000L));
         }
         case 450 -> picture = "3-night.png";
         case 455 -> Fullbright.turn(true);
         case 470 -> picture = "4-fullbright.png";
         case 475 -> Fullbright.turn(false);
         case 480 -> {
            LINES.add("INFO fps " + game.fpsString);
            LINES.add("INFO tick ms " + server.getAverageTickTimeNanos() / 1.0E6);
         }
         case LandChecks.END -> {
            if (ONLY_LAND) {
               guard("write", () -> Files.write(Path.of("selftest.txt"), LINES));
               game.stop();
            } else {
               this.tour = Tour.inside();
            }
         }
         default -> {
         }
      }
   }

   static void expect(String what, boolean good, String detail) {
      LINES.add((good ? "PASS " : "FAIL ") + what + " " + detail);
   }

   static void guard(String what, Task task) {
      try {
         task.run();
      } catch (Throwable t) {
         LINES.add("FAIL " + what + " threw " + t);
         t.printStackTrace();
      }
   }

   interface Task {
      void run() throws Exception;
   }
}
