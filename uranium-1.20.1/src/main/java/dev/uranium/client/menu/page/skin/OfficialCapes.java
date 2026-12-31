package dev.uranium.client.menu.page.skin;

import com.google.common.hash.Hashing;
import dev.uranium.Uranium;
import dev.uranium.client.menu.data.Closet;
import dev.uranium.client.menu.data.Mojang;
import dev.uranium.client.menu.data.OfficialCape;
import dev.uranium.client.menu.data.PictureFile;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.Util;
import org.jetbrains.annotations.Nullable;

final class OfficialCapes {
   private static final int LINES = 4;
   private final Map<String, Garment> ready = new HashMap<>();
   private final Set<String> underway = new HashSet<>();
   private final Set<String> missing = new HashSet<>();
   private final CompletableFuture<?>[] lines = new CompletableFuture[4];
   private int next;
   private final Runnable arrived;

   OfficialCapes(Runnable arrived) {
      this.arrived = arrived;
      Arrays.fill(this.lines, CompletableFuture.completedFuture(null));
   }

   @Nullable Garment get(String id) {
      Garment garment = this.ready.get(id);
      OfficialCape cape = garment == null && !this.underway.contains(id) && !this.missing.contains(id) ? OfficialCape.byId(id) : null;
      if (cape != null) {
         this.fetch(cape, problem -> {});
      }

      return garment;
   }

   void fetchAll(Consumer<Throwable> failed) {
      for (OfficialCape cape : OfficialCape.ALL) {
         if (!this.ready.containsKey(cape.id()) && !this.underway.contains(cape.id())) {
            this.fetch(cape, failed);
         }
      }
   }

   private void fetch(OfficialCape cape, Consumer<Throwable> failed) {
      this.underway.add(cape.id());
      this.missing.remove(cape.id());
      Mojang mojang = Wardrobe.mojang();
      String file = Hashing.sha1().hashUnencodedChars(cape.texture()).toString();
      Path kept = Minecraft.getInstance().getSkinManager().skinsDirectory.toPath().resolve(file.substring(0, 2)).resolve(file);
      int line = this.next++ % 4;
      CompletableFuture<Garment> arriving = this.lines[line].handleAsync((before, problem) -> {
         try {
            return load(cape, kept, mojang);
         } catch (IOException e) {
            throw new CompletionException(e);
         }
      }, Util.ioPool());
      this.lines[line] = arriving;
      arriving.whenCompleteAsync((garment, problem) -> {
         this.underway.remove(cape.id());
         if (problem == null) {
            this.ready.put(cape.id(), garment);
            this.arrived.run();
         } else {
            Uranium.LOGGER.info("The cape {} did not come: {}", cape.name(), problem.toString());
            this.missing.add(cape.id());
            failed.accept(problem.getCause() == null ? problem : problem.getCause());
         }
      }, Minecraft.getInstance());
   }

   private static Garment load(OfficialCape cape, Path kept, Mojang mojang) throws IOException {
      if (Files.isRegularFile(kept)) {
         try {
            return read(Files.readAllBytes(kept));
         } catch (IOException e) {
            Uranium.LOGGER.info("The kept picture of the cape {} is broken and gets fetched again", cape.name());
         }
      }

      byte[] png = mojang.picture(cape.texture());
      Garment garment = read(png);

      try {
         Files.createDirectories(kept.getParent());
         Path part = Files.createTempFile(kept.getParent(), "cape", null);
         Files.write(part, png);
         Files.move(part, kept, StandardCopyOption.REPLACE_EXISTING);
      } catch (IOException e) {
         Uranium.LOGGER.warn("Could not keep the picture of the cape {}", cape.name(), e);
      }

      return garment;
   }

   private static Garment read(byte[] png) throws IOException {
      PictureFile.Size size = PictureFile.size(png);
      if (!Closet.Shape.CAPE.fits(size.width(), size.height())) {
         throw new IOException("This is no cape");
      } else {
         return Garment.cape(png);
      }
   }
}
