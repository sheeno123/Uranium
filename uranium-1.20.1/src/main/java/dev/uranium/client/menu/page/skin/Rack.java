package dev.uranium.client.menu.page.skin;

import dev.uranium.Uranium;
import dev.uranium.client.menu.data.Closet;
import java.io.IOException;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import net.minecraft.client.Minecraft;
import net.minecraft.Util;
import org.jetbrains.annotations.Nullable;

final class Rack {
   private final Closet closet;
   private final Rack.Reader reader;
   private final Map<String, @Nullable Garment> read = new HashMap<>();

   Rack(Closet closet, Rack.Reader reader) {
      this.closet = closet;
      this.reader = reader;
   }

   @Nullable Garment get(String name) {
      if (!this.read.containsKey(name)) {
         this.read.put(name, this.read(name));
      }

      return this.read.get(name);
   }

   private @Nullable Garment read(String name) {
      try {
         return this.closet.has(name) ? this.reader.read(this.closet.read(name)) : null;
      } catch (IOException | RuntimeException e) {
         Uranium.LOGGER.warn("Could not read the imported picture {}", name, e);
         return null;
      }
   }

   CompletableFuture<List<String>> names() {
      Set<String> known = Set.copyOf(this.read.keySet());
      return CompletableFuture.<Entry<List<String>, Map<String, Garment>>>supplyAsync(() -> {
         Map<String, Garment> found = new HashMap<>();
         List<String> names = this.closet.names();

         for (String name : names) {
            if (!known.contains(name)) {
               found.put(name, this.read(name));
            }
         }

         return Map.entry(names, found);
      }, Util.ioPool()).thenApplyAsync(answer -> {
         answer.getValue().forEach(this.read::putIfAbsent);
         return answer.getKey().stream().filter(name -> this.read.get(name) != null).toList();
      }, Minecraft.getInstance());
   }

   CompletableFuture<String> add(Path picture) {
      return this.add(closet -> closet.add(picture));
   }

   CompletableFuture<String> add(Rack.Source source) {
      return CompletableFuture.<Entry<String, Garment>>supplyAsync(() -> {
         try {
            String name = source.addTo(this.closet);
            Garment garment = this.read(name);
            if (garment == null) {
               this.closet.remove(name);
               throw new IOException("The picture cannot be read");
            } else {
               return Map.entry(name, garment);
            }
         } catch (IOException e) {
            throw new CompletionException(e);
         }
      }, Util.ioPool()).thenApplyAsync(added -> {
         this.read.put(added.getKey(), added.getValue());
         return added.getKey();
      }, Minecraft.getInstance());
   }

   void remove(String name) throws IOException {
      this.closet.remove(name);
      this.read.remove(name);
   }

   @FunctionalInterface
   interface Reader {
      Garment read(byte[] var1) throws IOException;
   }

   @FunctionalInterface
   interface Source {
      String addTo(Closet var1) throws IOException;
   }
}
