package dev.uranium.client.menu.data;

import dev.uranium.Uranium;
import dev.uranium.client.menu.widget.Picture;
import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.Util;
import org.jetbrains.annotations.Nullable;

public final class WorldFiles {
   private static final int LARGE_PICTURES_KEPT = 24;
   private final Map<String, Picture> small = new ConcurrentHashMap<>();
   private final Map<String, Picture> large = new ConcurrentHashMap<>();
   private final Map<String, Long> sizes = new ConcurrentHashMap<>();
   private final AtomicInteger changes = new AtomicInteger();
   private volatile String chosen = "";
   private volatile boolean closed;

   public int changes() {
      return this.changes.get();
   }

   public @Nullable Picture small(String id) {
      return this.small.get(id);
   }

   public @Nullable Picture large(String id) {
      return this.large.get(id);
   }

   public @Nullable Long size(String id) {
      return this.sizes.get(id);
   }

   public void readAll(List<WorldFiles.Place> worlds) {
      Util.ioPool().execute(() -> {
         for (WorldFiles.Place world : worlds) {
            if (this.closed) {
               return;
            }

            if (!this.small.containsKey(world.id)) {
               this.readPicture(world);
            }
         }
      });
   }

   public void choose(WorldFiles.Place world) {
      this.chosen = world.id;
      if (!this.large.containsKey(world.id)) {
         Util.ioPool().execute(() -> this.readPicture(world));
      }

      if (!this.sizes.containsKey(world.id)) {
         Util.ioPool().execute(() -> this.measure(world));
      }
   }

   public void forget(String id) {
      this.small.remove(id);
      this.large.remove(id);
      this.sizes.remove(id);
   }

   public void close() {
      this.closed = true;
   }

   private void readPicture(WorldFiles.Place world) {
      LastFrame.finishWriting();

      try {
         Path file = LastFrame.fileIn(world.folder);
         if (!PictureFile.exists(file)) {
            file = world.icon;
         }

         if (file == null || !PictureFile.exists(file)) {
            return;
         }

         Picture picture = PictureFile.read(file);
         this.small.put(world.id, picture.fill(20, 20));
         if (world.id.equals(this.chosen)) {
            if (this.large.size() >= 24) {
               this.large.clear();
            }

            this.large.put(world.id, picture.width() > 190 ? picture.fill(190, 90) : picture);
            this.changes.incrementAndGet();
         }
      } catch (IOException | RuntimeException e) {
         Uranium.LOGGER.warn("Could not read the picture of the world {}: {}", world.id, e.toString());
      }
   }

   private void measure(final WorldFiles.Place world) {
      final long[] bytes = new long[]{0L};

      try {
         Files.walkFileTree(world.folder, new SimpleFileVisitor<Path>() {
            public FileVisitResult visitFile(Path file, BasicFileAttributes attributes) {
               bytes[0] = bytes[0] + attributes.size();
               return WorldFiles.this.isWanted(world) ? FileVisitResult.CONTINUE : FileVisitResult.TERMINATE;
            }

            public FileVisitResult visitFileFailed(Path file, IOException problem) {
               return FileVisitResult.CONTINUE;
            }

            public FileVisitResult postVisitDirectory(Path folder, @Nullable IOException problem) {
               return FileVisitResult.CONTINUE;
            }
         });
      } catch (IOException e) {
         Uranium.LOGGER.warn("Could not find out how large the world {} is: {}", world.id, e.toString());
         return;
      }

      if (this.isWanted(world)) {
         this.sizes.put(world.id, bytes[0]);
         this.changes.incrementAndGet();
      }
   }

   private boolean isWanted(WorldFiles.Place world) {
      return !this.closed && world.id.equals(this.chosen);
   }

   public record Place(String id, Path folder, @Nullable Path icon) {
   }
}
