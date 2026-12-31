package dev.uranium.client.menu.data;

import com.mojang.blaze3d.platform.NativeImage;
import dev.uranium.Uranium;
import dev.uranium.client.menu.draw.FrameShrinker;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import net.minecraft.client.Minecraft;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.Util;
import net.minecraft.world.level.storage.LevelResource;

public final class LastFrame {
   private static final String FILE = "uranium-last-frame.png";
   private static final int WIDTH = 480;
   private static final int HEIGHT = 270;
   private static final long PATIENCE_MS = 1000L;
   private static boolean wanted;
   private static boolean fresh;
   private static volatile CompletableFuture<Void> writing = CompletableFuture.completedFuture(null);

   private LastFrame() {
   }

   public static Path fileIn(Path world) {
      return world.resolve("uranium-last-frame.png");
   }

   public static void keepOld() {
      fresh = true;
      wanted = false;
   }

   public static void pausing() {
      wanted = !fresh && Minecraft.getInstance().hasSingleplayerServer();
   }

   public static boolean isWanted() {
      return wanted;
   }

   public static void playing() {
      fresh = false;
      wanted = false;
   }

   public static void leaving() {
      Minecraft game = Minecraft.getInstance();
      // while the game closes, other mods have already freed what they draw with
      if (game.isRunning() && !fresh && game.level != null && game.player != null && game.hasSingleplayerServer()) {
         try {
            wanted = true;
            game.runTick(true);
         } catch (RuntimeException e) {
            Uranium.LOGGER.warn("Could not keep a picture of the world", e);
         } finally {
            wanted = false;
         }
      }
   }

   public static void worldIsDrawn() {
      if (wanted) {
         wanted = false;
         Minecraft game = Minecraft.getInstance();
         IntegratedServer server = game.getSingleplayerServer();
         if (server != null) {
            Path file = server.getWorldPath(LevelResource.ROOT).resolve("uranium-last-frame.png").normalize();
            CompletableFuture<Void> done = new CompletableFuture<>();

            try {
               FrameShrinker.shrink(game.getMainRenderTarget(), 480, 270, picture -> Util.ioPool().execute(() -> {
                  write(picture, file);
                  done.complete(null);
               }));
               fresh = true;
               writing = done;
            } catch (RuntimeException e) {
               Uranium.LOGGER.warn("Could not keep a picture of the world", e);
            }
         }
      }
   }

   static void finishWriting() {
      try {
         writing.get(1000L, TimeUnit.MILLISECONDS);
      } catch (Exception e) {
         Uranium.LOGGER.warn("The last picture of a world is not written yet: {}", e.toString());
      }
   }

   private static synchronized void write(NativeImage picture, Path file) {
      Path unfinished = file.resolveSibling("uranium-last-frame.png.tmp");

      try (picture) {
         if (Files.isDirectory(file.getParent())) {
            picture.writeToFile(unfinished);
            Files.move(unfinished, file, StandardCopyOption.REPLACE_EXISTING);
         }
      } catch (IOException e) {
         Uranium.LOGGER.warn("Could not keep a picture of the world: {}", e.toString());
      }
   }
}
