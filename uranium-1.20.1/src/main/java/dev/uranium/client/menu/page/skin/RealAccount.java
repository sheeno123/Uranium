package dev.uranium.client.menu.page.skin;

import com.mojang.authlib.EnvironmentParser;
import com.mojang.authlib.minecraft.MinecraftProfileTexture;
import com.mojang.authlib.yggdrasil.YggdrasilEnvironment;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.minecraft.MinecraftProfileTexture.Type;
import dev.uranium.Uranium;
import dev.uranium.client.menu.data.Mojang;
import dev.uranium.client.menu.data.OfficialCape;
import dev.uranium.client.menu.data.PictureFile;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.Util;
import org.jetbrains.annotations.Nullable;

final class RealAccount {
   private static final long FRESH = TimeUnit.MINUTES.toNanos(1L);
   private static final int[] PATIENCE = new int[]{1, 4, 10, 30, 60};
   private final Minecraft game = Minecraft.getInstance();
   private @Nullable Mojang.Account known;
   private @Nullable Throwable problem;
   private boolean isAsking;
   private boolean isSending;
   private long asked;
   private int version;
   private int profiles;

   static boolean isUsable() {
      return EnvironmentParser.getEnvironmentFromProperties().map(YggdrasilEnvironment.PROD.getEnvironment()::equals).orElse(true);
   }

   int version() {
      return this.version;
   }

   int profiles() {
      return this.profiles;
   }

   @Nullable Mojang.Account known() {
      return this.known;
   }

   @Nullable Throwable problem() {
      return this.problem;
   }

   boolean isSending() {
      return this.isSending;
   }

   List<Mojang.OwnedCape> capes() {
      return this.known == null ? List.of() : this.known.capes();
   }

   @Nullable Mojang.OwnedCape owned(OfficialCape cape) {
      for (Mojang.OwnedCape owned : this.capes()) {
         if (owned.texture().equals(cape.texture())) {
            return owned;
         }
      }

      return null;
   }

   void ask() {
      if (isUsable() && !this.isAsking && !this.isSending && (this.asked == 0L || System.nanoTime() - this.asked >= FRESH || this.problem != null)) {
         this.isAsking = true;
         this.run(Mojang::account, (account, problem) -> {
            this.isAsking = false;
            this.asked = System.nanoTime();
            this.problem = problem;
            this.known = account == null ? this.known : account;
            this.version++;
         });
      }
   }

   void wearSkin(Garment skin, boolean slim, Consumer<@Nullable Throwable> done) {
      this.change((mojang, token) -> mojang.wearSkin(token, PictureFile.bare(skin.png()), slim), done);
   }

   void wearCape(Mojang.OwnedCape cape, Consumer<@Nullable Throwable> done) {
      this.change((mojang, token) -> mojang.wearCape(token, cape.id()), done);
   }

   void wearNoCape(Consumer<@Nullable Throwable> done) {
      this.change(Mojang::wearNoCape, done);
   }

   private void change(RealAccount.Change change, Consumer<@Nullable Throwable> done) {
      if (isUsable() && !this.isSending) {
         this.isSending = true;
         this.run(change, (account, problem) -> {
            this.isSending = false;
            if (account != null) {
               Uranium.LOGGER.info("The account wears something else now");
               this.known = account;
               this.problem = null;
               this.asked = System.nanoTime();
               this.version++;
               this.renewProfile(account, 0);
            }

            done.accept(problem);
         });
      }
   }

   private void run(RealAccount.Change change, RealAccount.Done done) {
      Mojang mojang = Wardrobe.mojang();
      String token = this.game.getUser().getAccessToken();
      CompletableFuture.<Mojang.Account>supplyAsync(() -> {
         try {
            return change.send(mojang, token);
         } catch (IOException e) {
            throw new CompletionException(e);
         }
      }, Util.ioPool()).whenCompleteAsync((account, problem) -> {
         Throwable cause = problem instanceof CompletionException && problem.getCause() != null ? problem.getCause() : problem;
         if (cause != null) {
            Uranium.LOGGER.info("Mojang's service: {}", cause.toString());
         }

         done.accept(account, cause);
      }, this.game);
   }

   private void renewProfile(Mojang.Account wanted, int attempt) {
      CompletableFuture.supplyAsync(
            () -> this.game.getMinecraftSessionService().fillProfileProperties(new GameProfile(this.game.getUser().getGameProfile().getId(), this.game.getUser().getName()), true),
            CompletableFuture.delayedExecutor(PATIENCE[attempt], TimeUnit.SECONDS, Util.ioPool())
         )
         .whenCompleteAsync((result, problem) -> {
            if (this.known == wanted) {
               boolean isLast = attempt == PATIENCE.length - 1;
               if (result == null || !isLast && !this.shows(result, wanted)) {
                  if (!isLast) {
                     this.renewProfile(wanted, attempt + 1);
                  }
               } else {
                  this.game.getProfileProperties().clear();
                  this.game.getProfileProperties().putAll(result.getProperties());
                  this.profiles++;
               }
            }
         }, this.game);
   }

   private boolean shows(GameProfile result, Mojang.Account wanted) {
      Map<Type, MinecraftProfileTexture> textures = this.game.getMinecraftSessionService().getTextures(result, false);
      return hash(textures.get(Type.SKIN)).equals(wanted.skin()) && hash(textures.get(Type.CAPE)).equals(wanted.cape());
   }

   private static String hash(@Nullable MinecraftProfileTexture texture) {
      return texture == null ? "" : texture.getHash();
   }

   @FunctionalInterface
   private interface Change {
      Mojang.Account send(Mojang var1, String var2) throws IOException;
   }

   @FunctionalInterface
   private interface Done {
      void accept(@Nullable Mojang.Account var1, @Nullable Throwable var2);
   }
}
