package dev.uranium.client.menu.page.skin;

import com.google.common.hash.Hashing;
import com.mojang.blaze3d.platform.NativeImage;
import dev.uranium.client.menu.data.PictureFile;
import dev.uranium.client.menu.widget.Picture;
import dev.uranium.client.menu.widget.SkinPictures;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.HttpTexture;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.ResourceLocation;
import javax.annotation.Nullable;

final class Garment {
   private static final String SLIM = "slim ";
   private static final String CLASSIC = "classic ";
   private final Picture picture;
   private final Picture icon;
   private final boolean slim;
   private final boolean wings;
   private final String id;
   private final String player;
   private final byte[] png;
   private @Nullable ResourceLocation texture;

   private Garment(Picture picture, Picture icon, boolean slim, boolean wings, String id, String player, byte[] png) {
      this.picture = picture;
      this.icon = icon;
      this.slim = slim;
      this.wings = wings;
      this.id = id;
      this.player = player;
      this.png = png;
   }

   static Garment skin(byte[] png) throws IOException {
      String note = PictureFile.note(png);
      boolean slim = note.startsWith("slim ") || !note.startsWith("classic ") && SkinPictures.isSlim(PictureFile.read(png));
      NativeImage image = legacy(NativeImage.read(new ByteArrayInputStream(png)));

      try (image) {
         Picture picture = PictureFile.of(image);
         return new Garment(picture, SkinPictures.face(picture), slim, false, "wardrobe/skin/" + hash(png), note.substring(note.indexOf(32) + 1), png);
      }
   }

   /** The game turns old skins of 64 x 32 into new ones, and lets go of those that are none. */
   private static NativeImage legacy(NativeImage image) throws IOException {
      NativeImage skin = new HttpTexture(null, "", DefaultPlayerSkin.getDefaultTexture(), true, null).processLegacySkin(image);
      if (skin == null) {
         throw new IOException("This is no skin");
      } else {
         return skin;
      }
   }

   static byte[] copied(byte[] png, String player, boolean slim) throws IOException {
      return PictureFile.withNote(png, (slim ? "slim " : "classic ") + player);
   }

   static Garment cape(byte[] png) throws IOException {
      Picture picture = PictureFile.read(png);
      return new Garment(picture, SkinPictures.capeFront(picture), false, SkinPictures.hasWings(picture), "wardrobe/cape/" + hash(png), "", png);
   }

   private static String hash(byte[] png) {
      return Hashing.sha256().hashBytes(png).toString();
   }

   Picture picture() {
      return this.picture;
   }

   Picture icon() {
      return this.icon;
   }

   boolean isSlim() {
      return this.slim;
   }

   String player() {
      return this.player;
   }

   byte[] png() {
      return this.png;
   }

   boolean hasWings() {
      return this.wings;
   }

   ResourceLocation texture() {
      if (this.texture == null) {
         ResourceLocation place = ResourceLocation.fromNamespaceAndPath("uranium", this.id);

         NativeImage image = new NativeImage(this.picture.width(), this.picture.height(), false);
         int[] pixels = this.picture.argb();

         for (int i = 0; i < pixels.length; i++) {
            int color = pixels[i];
            int abgr = color & 0xFF00FF00 | (color & 0xFF) << 16 | color >> 16 & 0xFF;
            image.setPixelRGBA(i % this.picture.width(), i / this.picture.width(), abgr);
         }

         Minecraft.getInstance().getTextureManager().register(place, new DynamicTexture(image));
         this.texture = place;
      }

      return this.texture;
   }
}
