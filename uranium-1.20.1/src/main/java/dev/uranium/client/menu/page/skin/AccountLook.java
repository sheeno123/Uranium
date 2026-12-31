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
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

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
      this(CompletableFuture.completedFuture(Minecraft.getInstance().getUser().getGameProfile()));
   }

   AccountLook(CompletableFuture<GameProfile> profile) {
      profile.thenAcceptAsync(who -> {
         this.usualSkin = DefaultPlayerSkin.getDefaultSkin(UUIDUtil.getOrCreatePlayerUUID(who));
         this.usualSlim = "slim".equals(DefaultPlayerSkin.getSkinModelName(UUIDUtil.getOrCreatePlayerUUID(who)));
         this.changed = true;
         this.game.getSkinManager().registerSkins(who, (type, place, texture) -> {
            this.found.put(type, texture);
            this.changed = true;
         }, false);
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
      Path downloads = this.game.getSkinManager().skinsDirectory.toPath();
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