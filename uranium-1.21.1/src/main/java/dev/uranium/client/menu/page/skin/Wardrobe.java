package dev.uranium.client.menu.page.skin;

import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.uranium.Uranium;
import dev.uranium.client.menu.data.Closet;
import dev.uranium.client.menu.data.Mojang;
import dev.uranium.client.menu.data.Outfit;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import net.neoforged.fml.loading.FMLPaths;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import javax.annotation.Nullable;

public final class Wardrobe {
   private static final Path FOLDER = FMLPaths.CONFIGDIR.get().resolve("uranium");
   private static final String NAMELESS = "Imported";
   private static final ResourceLocation URANIUM_CAPE = ResourceLocation.fromNamespaceAndPath("uranium", "textures/cape/uranium.png");
   private static final ResourceLocation PLAIN_WINGS = ResourceLocation.parse("textures/entity/elytra.png");
   static final Rack SKINS = new Rack(new Closet(FOLDER.resolve("skins"), Closet.Shape.SKIN, "Imported"), Garment::skin);
   static final Rack CAPES = new Rack(new Closet(FOLDER.resolve("capes"), Closet.Shape.CAPE, "Imported"), Garment::cape);
   static final OfficialCapes OFFICIAL = new OfficialCapes(Wardrobe::update);
   static final RealAccount REAL = new RealAccount();
   private static final Outfit OUTFIT = Outfit.read(FOLDER.resolve("wardrobe.properties"));
   private static @Nullable Garment uraniumCape;
   private static @Nullable Mojang mojang;
   private static boolean changed = !OUTFIT.isAccount();

   private Wardrobe() {
   }

   /** Whether this player wears something else than their account. */
   public static boolean dresses(GameProfile profile) {
      LocalPlayer player = changed ? Minecraft.getInstance().player : null;
      return player != null && player.getUUID().equals(profile.getId()) && RenderSystem.isOnRenderThread();
   }

   public static ResourceLocation skin(ResourceLocation original) {
      Garment skin = wornSkin();
      return skin == null ? original : skin.texture();
   }

   public static PlayerSkin.Model model(PlayerSkin.Model original) {
      Garment skin = wornSkin();
      Boolean slim = slim() != null ? slim() : (skin == null ? null : skin.isSlim());
      return slim == null ? original : (slim ? PlayerSkin.Model.SLIM : PlayerSkin.Model.WIDE);
   }

   public static @Nullable ResourceLocation cape(@Nullable ResourceLocation original) {
      Garment garment = wornCape();
      return switch (OUTFIT.cape().source()) {
         case ACCOUNT -> original;
         case NONE -> null;
         case URANIUM -> URANIUM_CAPE;
         case OFFICIAL, IMPORTED -> garment == null ? original : garment.texture();
      };
   }

   /** Without a picture of wings on the cape the game draws its plain ones. */
   public static @Nullable ResourceLocation wings(@Nullable ResourceLocation original) {
      Garment garment = wornCape();
      return switch (OUTFIT.cape().source()) {
         case OFFICIAL, IMPORTED -> garment == null ? original : (garment.hasWings() ? garment.texture() : PLAIN_WINGS);
         case URANIUM -> original == null ? PLAIN_WINGS : original;
         default -> original;
      };
   }

   static Mojang mojang() {
      if (mojang == null) {
         mojang = new Mojang(Mojang.Places.REAL, Minecraft.getInstance().getProxy());
      }

      return mojang;
   }

   static @Nullable Garment uraniumCape() {
      if (uraniumCape == null) {
         try (InputStream stream = Minecraft.getInstance().getResourceManager().open(URANIUM_CAPE)) {
            uraniumCape = Garment.cape(stream.readAllBytes());
         } catch (IOException e) {
            Uranium.LOGGER.warn("Could not read the Uranium cape", e);
         }
      }

      return uraniumCape;
   }

   static Outfit.Piece skin() {
      Outfit.Piece skin = OUTFIT.skin();
      return skin.source() == Outfit.Source.IMPORTED && SKINS.get(skin.name()) == null ? Outfit.Piece.ACCOUNT : skin;
   }

   static Outfit.Piece cape() {
      Outfit.Piece cape = OUTFIT.cape();
      return cape.source() == Outfit.Source.IMPORTED && CAPES.get(cape.name()) == null ? Outfit.Piece.ACCOUNT : cape;
   }

   static @Nullable Garment wornSkin() {
      Outfit.Piece skin = OUTFIT.skin();
      return skin.source() == Outfit.Source.IMPORTED ? SKINS.get(skin.name()) : null;
   }

   static @Nullable Garment wornCape() {
      Outfit.Piece cape = OUTFIT.cape();

      return switch (cape.source()) {
         case ACCOUNT, NONE -> null;
         case URANIUM -> uraniumCape();
         case OFFICIAL -> OFFICIAL.get(cape.name());
         case IMPORTED -> CAPES.get(cape.name());
      };
   }

   static @Nullable Boolean slim() {
      return skin().equals(OUTFIT.skin()) ? OUTFIT.slim() : null;
   }

   static void wearSkin(Outfit.Piece piece) {
      OUTFIT.wearSkin(piece);
      update();
   }

   static void wearCape(Outfit.Piece piece) {
      OUTFIT.wearCape(piece);
      update();
   }

   static void setSlim(@Nullable Boolean slim) {
      OUTFIT.setSlim(slim);
      update();
   }

   private static void update() {
      changed = !OUTFIT.isAccount();
   }

   public static String skinName() {
      Outfit.Piece skin = skin();
      return skin.source() == Outfit.Source.IMPORTED ? skin.name() : Minecraft.getInstance().getUser().getName();
   }
}
