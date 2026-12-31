package dev.uranium.client.menu.page.skin;

import com.google.common.hash.Hashing;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.minecraft.MinecraftProfileTexture;
import com.mojang.authlib.minecraft.MinecraftProfileTexture.Type;
import dev.uranium.Uranium;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import javax.annotation.Nullable;

/** What an account wears. The game downloads it, and the pictures are read from where it keeps them. */
final class AccountLook {
   private final Minecraft game = Minecraft.getInstance();
   private final Map<Type, MinecraftProfileTexture> found = new EnumMap<>(Type.class);
   private @Nullable ResourceLocation usualSkin;
   private boolean usualSlim;
   private boolean changed;
   private @Nullable CompletableFuture<AccountLook.Pictures> reading;
   private AccountLook.Pictures pictures = new AccountLook.Pictures(null, null, false);

   AccountLook() {
      this(CompletableFuture.supplyAsync(Minecraft.getInstance()::getGameProfile, Util.ioPool()));
   }

   AccountLook(CompletableFuture<GameProfile> profile) {
      profile.thenAcceptAsync(who -> {
         this.usualSkin = DefaultPlayerSkin.get(who).texture();
         this.usualSlim = DefaultPlayerSkin.get(who).model() == PlayerSkin.Model.SLIM;
         this.changed = true;
         this.game.getSkinManager().getOrLoad(who).thenApplyAsync(loaded -> this.game.getMinecraftSessionService().getTextures(who), Util.ioPool()).thenAcceptAsync(textures -> {
            if (textures.skin() != null) {
               this.found.put(Type.SKIN, textures.skin());
            }

            if (textures.cape() != null) {
               this.found.put(Type.CAPE, textures.cape());
            }

            this.changed = true;
         }, this.game);
      }, this.game);
   }

   boolean update() {
      if (this.changed && this.reading == null) {
         this.changed = false;
         MinecraftProfileTexture skin = this.found.get(Type.SKIN);
         MinecraftProfileTexture cape = this.found.get(Type.CAPE);
         ResourceLocation usual = this.usualSkin;
         boolean slim = skin == null ? this.usualSlim : "slim".equals(skin.getMetadata("model"));
         this.reading = CompletableFuture.supplyAsync(
            () -> new AccountLook.Pictures(
               this.read(() -> skin == null ? this.packaged(usual) : this.downloaded(skin), Garment::skin),
               cape == null ? null : this.read(() -> this.downloaded(cape), Garment::cape),
               slim
            ),
            Util.ioPool()
         );
      }

      if (this.reading != null && this.reading.isDone()) {
         this.pictures = this.reading.join();
         this.reading = null;
         return true;
      } else {
         return false;
      }
   }

   private @Nullable Garment read(AccountLook.File file, Rack.Reader reader) {
      try {
         return reader.read(file.bytes());
      } catch (IOException | RuntimeException e) {
         Uranium.LOGGER.warn("Could not read what the account wears", e);
         return null;
      }
   }

   private byte[] packaged(ResourceLocation place) throws IOException {
      try (InputStream stream = this.game.getResourceManager().open(place)) {
         return stream.readAllBytes();
      }
   }

   private byte[] downloaded(MinecraftProfileTexture texture) throws IOException {
      String hash = Hashing.sha1().hashUnencodedChars(texture.getHash()).toString();
      Path downloads = this.game.getSkinManager().skinTextures.root;
      return Files.readAllBytes(downloads.resolve(hash.substring(0, 2)).resolve(hash));
   }

   @Nullable Garment skin() {
      return this.pictures.skin;
   }

   @Nullable Garment cape() {
      return this.pictures.cape;
   }

   boolean isSlim() {
      return this.pictures.slim;
   }

   @FunctionalInterface
   private interface File {
      byte[] bytes() throws IOException;
   }

   private record Pictures(@Nullable Garment skin, @Nullable Garment cape, boolean slim) {
   }
}