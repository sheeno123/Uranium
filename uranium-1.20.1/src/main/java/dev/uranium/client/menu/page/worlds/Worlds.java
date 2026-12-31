package dev.uranium.client.menu.page.worlds;

import dev.uranium.Uranium;
import dev.uranium.client.menu.data.LastFrame;
import dev.uranium.client.menu.data.WorldFiles;
import dev.uranium.client.menu.page.Buttons;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.gui.screens.worldselection.WorldSelectionList;
import net.minecraft.util.DirectoryLock;
import net.minecraft.world.level.storage.LevelStorageException;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.level.storage.LevelStorageSource.LevelStorageAccess;
import net.minecraft.world.level.storage.LevelSummary;

final class Worlds {
   private Worlds() {
   }

   private static LevelStorageSource source() {
      return Minecraft.getInstance().getLevelSource();
   }

   private static Path folder(String id) {
      return source().getBaseDir().resolve(id);
   }

   static CompletableFuture<List<LevelSummary>> read() throws LevelStorageException {
      return source().loadLevelSummaries(source().findLevelCandidates());
   }

   static WorldFiles.Place placeOf(LevelSummary world) {
      return new WorldFiles.Place(world.getLevelId(), folder(world.getLevelId()), world.getIcon());
   }

   static boolean isInUse(String id) {
      try {
         return DirectoryLock.isLocked(folder(id));
      } catch (IOException e) {
         return false;
      }
   }

   /** The game keeps what happens to a world in the rows of its own list. */
   private static WorldSelectionList.WorldListEntry entry(LevelSummary world, SelectWorldScreen screen) {
      Buttons.of(screen);
      WorldSelectionList list = new WorldSelectionList(screen, Minecraft.getInstance(), 0, 0, 0, 0, 36, "", null);
      return list.new WorldListEntry(list, world);
   }

   static void play(LevelSummary world, SelectWorldScreen screen) {
      entry(world, screen).joinWorld();
   }

   static void edit(LevelSummary world, SelectWorldScreen screen) {
      entry(world, screen).editWorld();
   }

   static void recreate(LevelSummary world, SelectWorldScreen screen) {
      entry(world, screen).recreateWorld();
   }

   static void delete(String id) {
      try (LevelStorageAccess world = source().createAccess(id)) {
         world.deleteLevel();
      } catch (IOException e) {
         SystemToast.onWorldDeleteFailure(Minecraft.getInstance(), id);
         Uranium.LOGGER.error("Could not delete the world {}", id, e);
      }
   }

   static boolean resetIcon(LevelStorageAccess world) {
      boolean found = world.getIconFile().map(Worlds::remove).orElse(false);
      return remove(LastFrame.fileIn(folder(world.getLevelId()))) | found;
   }

   private static boolean remove(Path picture) {
      try {
         return Files.deleteIfExists(picture);
      } catch (IOException e) {
         Uranium.LOGGER.warn("Could not remove {}: {}", picture, e.toString());
         return false;
      }
   }
}