package dev.uranium.client.menu.draw;

import com.mojang.blaze3d.platform.NativeImage;
import dev.uranium.client.menu.data.PictureFile;
import dev.uranium.client.menu.glow.Glow;
import dev.uranium.client.menu.glow.GlowStore;
import dev.uranium.client.menu.text.Lettering;
import dev.uranium.client.menu.text.MenuFont;
import dev.uranium.client.menu.text.Shape;
import dev.uranium.client.menu.widget.Picture;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.IdentityHashMap;
import java.util.Map;

public final class MenuFiles {
   private static final String LOGO = "uranium";

   private MenuFiles() {
   }

   public static Picture picture(String name) {
      try (InputStream in = MenuFiles.class.getResourceAsStream("/assets/uranium/textures/" + name + ".png")) {
         if (in == null) {
            throw new IllegalStateException("The picture " + name + " is missing from the mod file");
         }

         try (NativeImage image = NativeImage.read(in)) {
            return PictureFile.of(image);
         }
      } catch (IOException e) {
         throw new UncheckedIOException("Could not read the picture " + name, e);
      }
   }

   private static MenuFont.Sheet ink(Picture picture) {
      return (x, y) -> picture.argb()[y * picture.width() + x] >>> 24 > 127;
   }

   public static MenuFont font() {
      return new MenuFont(ink(picture("font/menu")));
   }

   public static Lettering logo() {
      Picture mask = picture("gui/logo_mask");
      return Lettering.logo(ink(mask), mask.width(), mask.height());
   }

   public static GlowStore.Ready glows(Lettering logo) {
      Map<Shape, Glow> letters = new IdentityHashMap<>();

      for (int i = 0; i < logo.count(); i++) {
         letters.put(logo.letters()[i], glow("logo_" + "uranium".charAt(i), logo.widthOf(i)));
      }

      return new GlowStore.Ready(glow("dot", 4), glow("aura", 20), letters);
   }

   private static Glow glow(String name, int width) {
      Picture picture = picture("gui/glow/" + name);
      return new Glow(picture.width(), picture.height(), (picture.width() - width) / 2, picture.argb());
   }
}
