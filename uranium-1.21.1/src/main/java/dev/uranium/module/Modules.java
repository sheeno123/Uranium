package dev.uranium.module;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public final class Modules {
   private static final List<Module> ALL = new ArrayList<>();
   private static final Set<String> UNMEASURED = Set.of("sky.behind_land", "terrain.depth_clears", "terrain.gathered_uploads", "terrain.texture_level");

   private Modules() {
   }

   private static void add(String id, String name, String what, String parity, String... handledBy) {
      ALL.add(new Module(id, name, what, parity, null, List.of(handledBy)));
   }

   private static void addFor(String onlyWith, String id, String name, String what, String parity, String... handledBy) {
      ALL.add(new Module(id, name, what, parity, onlyWith, List.of(handledBy)));
   }

   public static List<Module> all() {
      return List.copyOf(ALL);
   }

   public static boolean isUnmeasured(String id) {
      return UNMEASURED.contains(id);
   }

   public static String groupName(String group) {
      return switch (group) {
         case "terrain" -> "Drawing the world";
         case "chunks" -> "Building chunks";
         case "entities" -> "Mobs";
         case "sky" -> "Sky";
         case "particles" -> "Particles";
         case "world" -> "World and mobs";
         case "generation" -> "New land";
         case "threads" -> "Processor";
         case "distant" -> "Distant land";
         case "shaders" -> "Shaders";
         case "view" -> "View";
         case "menus" -> "Menus";
         default -> throw new IllegalArgumentException("Group " + group + " has no name");
      };
   }

   static {
      add(
         "particles.removal",
         "Particles that disappear",
         "Takes finished particles out of the list in one pass. The game moves up to thousands of others for each of them.",
         "The others stay in the same order."
      );
      add(
         "particles.open_air",
         "Particles in open air",
         "Smoke and other particles that only have air around them move without a search for blocks in their way.",
         "They move just as far. Next to any block the game searches as before.",
         "asyncparticles"
      );
      add(
         "particles.light",
         "Particle light",
         "Looks up the light in each block once per frame instead of once per particle.",
         "Light cannot change in the middle of a frame.",
         "asyncparticles"
      );
      add(
         "threads.startup",
         "Faster startup",
         "Preloads crash report tools on a background thread while blocks and items are being set up.",
         "Everything is ready before the game opens its window, and nothing of the game itself changes.",
         "modernfix",
         "lazydfu"
      );
      add(
         "world.block_collisions",
         "Block collisions",
         "Reads blocks straight from the chunk and skips the blocks around a mob when none of them can reach it.",
         "The same blocks are found in the same order.",
         "lithium",
         "moonrise"
      );
      add(
         "world.entity_lookup",
         "Nearby mobs",
         "Goes straight to the parts of the world a mob touches instead of walking through every loaded one beside it.",
         "The same mobs are found in the same order.",
         "lithium",
         "moonrise"
      );
      add(
         "world.solid_mobs",
         "Mobs in the way",
         "A moving mob only asks boats, shulkers and the like whether they block it, not every cow around.",
         "The same ones get in the way, in the same order.",
         "lithium",
         "moonrise"
      );
      add(
         "world.pushing",
         "Mobs pushing each other",
         "Every mob looks for others to push away in every tick. Asks the same questions about them in one go.",
         "The same mobs are pushed, in the same order.",
         "lithium",
         "moonrise"
      );
      add(
         "world.chunk_search",
         "Finding chunks",
         "The server remembers all chunks it needed in this tick, not just the last four.",
         "The same chunks are found, and they stay loaded for just as long.",
         "lithium",
         "moonrise"
      );
      add(
         "world.chunk_heights",
         "Chunk heights",
         "Chunks remember how low and high the world goes. The game asks the world's settings for every single block it reads.",
         "It is the same number.",
         "lithium",
         "moonrise"
      );
      add(
         "world.random_ticks",
         "Things that grow",
         "Remembers which parts of a chunk have something that grows, melts or spreads, instead of asking all 24 of them in every tick.",
         "The same blocks get their turn, in the same order.",
         "moonrise"
      );
      add(
         "world.planned_ticks",
         "Planned block updates",
         "Water waiting in chunks that are too far away to run no longer costs time in every tick.",
         "The same updates run at the same time, in the same order.",
         "moonrise"
      );
      add(
         "world.point_search",
         "Beds and workplaces",
         "Villagers looking for a bed or a workplace skip the parts of the world that have none.",
         "The same places are found in the same order.",
         "lithium",
         "moonrise"
      );
      add(
         "world.nearest_first",
         "Who is closest",
         "Mobs that sort others by distance measure each distance once instead of again for every comparison.",
         "The order is the same, also for those that are equally far away.",
         "moonrise"
      );
      add(
         "world.brains",
         "Villager brains",
         "Keeps the things villagers and other smart mobs may do in one list instead of sets inside maps inside maps.",
         "The same things are tried in the same order.",
         "lithium"
      );
      add(
         "world.light_copies",
         "Light copies",
         "Copies only the light that changed. The game copies the light of the whole loaded world after every change.",
         "Every copy holds the same light.",
         "scalablelux",
         "moonrise"
      );
      add(
         "view.zoom",
         "Zoom",
         "Hold C to look closer. The wheel goes further. The key can be changed under Key Binds.",
         "Nothing changes until the key is held. Only the view gets closer, not how far you can reach.",
         "zoomify",
         "ok_zoomer",
         "okzoomer",
         "logical_zoom",
         "justzoom",
         "wi_zoom"
      );
      add(
         "view.fullbright",
         "Fullbright",
         "Lets you switch on full light everywhere, next to Brightness in the video settings.",
         "While it is switched off, nothing looks different. Mobs still spawn where it is really dark."
      );
      add(
         "entities.model_vertices",
         "Mob models",
         "Moves the 8 corners of each model box into place instead of all 24 vertices.",
         "The vertices are the same numbers.",
         "acceleratedrendering", "sodium", "vulkanmod"
      );
      add(
         "entities.render_prep",
         "Villager textures",
         "Remembers which textures villagers wear instead of putting their names together in every frame.",
         "Every villager wears the same textures."
      );
      add(
         "entities.out_of_sight",
         "Mobs out of sight",
         "Skips mobs where no line of sight can reach them, like the ones in the caves below you.",
         "Players and glowing, named or leashed mobs are never skipped.",
         "vulkanmod", "sodium",
         "entityculling"
      );
      add(
         "threads.order",
         "The game goes first",
         "On Windows, background work like generating and building chunks waits a moment when the threads that draw and run the game need the processor. On Linux and macOS this changes nothing.",
         "Everything still gets done the same way. Only who goes first changes.",
         "smoothboot",
         "threadtweak"
      );
      add(
         "world.still_chests",
         "Closed chests",
         "Skips the lids of chests that are closed and stay closed. The game moves all lids around the player in every tick, also those that don't move.",
         "A lid that moves or is told to does it at the same moment as before.",
         "particular"
      );
      add(
         "world.closing",
         "Closing a world",
         "Fixes a fault of the game: with very much left to load, after a very fast flight, closing a world could stop with an error before the last save.",
         "The same things are done in the same order, only not inside each other."
      );
      add(
         "world.saved_items",
         "Saving full containers",
         "While chunks with full chests, barrels and hoppers are saved, every stack goes through many steps on the server's thread. Now a stack without anything special on it takes one.",
         "What is saved is the same."
      );
      add(
         "world.sky_sources",
         "Where the sky ends",
         "Finds out how far the sky light reaches into a new chunk for all columns at once instead of one after the other.",
         "The same heights are found.",
         "scalablelux",
         "moonrise"
      );
      add(
         "generation.biome_search",
         "Finding biomes",
         "Keeps the list of climates in one array, so finding the best fitting biome doesn't jump all over the memory.",
         "The search goes in the same order, so it finds the same biome, also when two fit equally well.",
         "c2me"
      );
      add(
         "shaders.look",
         "Uranium shaders",
         "Lets you switch on sunlight, soft shadows and water that mirrors the sky, under Quality in the video settings.",
         "While they are switched off, nothing looks different and nothing is slower.",
         "iris"
      );
      add(
         "distant.land",
         "Distant land",
         "Lets you switch on land far beyond the loaded chunks, under Quality in the video settings.",
         "While it is switched off, nothing looks different and nothing is slower. Real chunks always stay as they are.",
         "distanthorizons",
         "voxy"
      );
      add(
         "menus.replace_vanilla_screens",
         "Uranium menus",
         "Opens Uranium's own menus instead of Minecraft's.",
         "Only the menus change, and everything that can be set in Minecraft's can still be reached."
      );
      add(
         "menus.settings_button",
         "Settings button",
         "Adds a button for Uranium's settings to Minecraft's own options.",
         "Everything else in Minecraft's menus stays as it is."
      );
      add(
         "menus.gui_size",
         "GUI size",
         "Adds sizes between Minecraft's whole GUI scales, in the video settings.",
         "With a whole size everything is drawn as before."
      );
      add(
         "menus.hidden_world",
         "Hidden world",
         "Hardly draws the world while Uranium's pause menu covers all of it.",
         "The dark picture behind the menu is finished by then. Changed settings and new chunks are still noticed."
      );
   }
}
