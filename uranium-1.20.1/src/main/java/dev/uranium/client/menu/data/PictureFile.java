package dev.uranium.client.menu.data;

import com.mojang.blaze3d.platform.NativeImage;
import dev.uranium.client.menu.widget.Picture;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.zip.CRC32;

public final class PictureFile {
   private static final long SIGNATURE = -8552249625308161526L;
   private static final int HEADER = 1229472850;
   private static final int START = 24;
   private static final int FIRST_CHUNK_END = 33;
   private static final int CHUNK = 12;
   private static final int TEXT = 1950701684;
   private static final int PALETTE = 1347179589;
   private static final int CLEAR = 1951551059;
   private static final int PIXELS = 1229209940;
   private static final int END = 1229278788;
   private static final String NOTE = "Uranium\u0000";
   private static final int LARGEST_SIDE = 1024;
   private static final int MOST_BYTES = 8388608;

   private PictureFile() {
   }

   public static boolean exists(Path file) {
      return Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS);
   }

   public static Picture read(Path file) throws IOException {
      long size = Files.size(file);
      if (size > 8388608L) {
         throw new IOException("The picture is too large: " + size + " bytes");
      } else {
         return read(Files.readAllBytes(file));
      }
   }

   public static Picture read(byte[] png) throws IOException {
      check(png);

      try (NativeImage image = NativeImage.read(new ByteArrayInputStream(png))) {
         return of(image);
      }
   }

   /** The pixels as ARGB, 1.20.1 keeps them as ABGR. */
   public static Picture of(NativeImage image) {
      int[] pixels = image.getPixelsRGBA();

      for (int i = 0; i < pixels.length; i++) {
         pixels[i] = pixels[i] & 0xFF00FF00 | (pixels[i] & 0xFF) << 16 | pixels[i] >> 16 & 0xFF;
      }

      return new Picture(image.getWidth(), image.getHeight(), pixels);
   }

   static void check(byte[] png) throws IOException {
      PictureFile.Size size = size(png);
      if (size.width < 1 || size.height < 1 || size.width > 1024 || size.height > 1024) {
         throw new IOException("The picture is too large: " + size.width + " x " + size.height);
      }
   }

   public static byte[] withNote(byte[] png, String note) throws IOException {
      size(png);
      byte[] text = ("Uranium\u0000" + note).getBytes(StandardCharsets.ISO_8859_1);
      ByteBuffer chunk = ByteBuffer.allocate(text.length + 12).putInt(text.length).putInt(1950701684).put(text);
      CRC32 sum = new CRC32();
      sum.update(chunk.array(), 4, text.length + 4);
      chunk.putInt((int)sum.getValue());
      if (png.length < 33) {
         throw new IOException("This PNG picture is cut off");
      } else {
         return ByteBuffer.allocate(png.length + chunk.capacity()).put(png, 0, 33).put(chunk.array()).put(png, 33, png.length - 33).array();
      }
   }

   public static String note(byte[] png) throws IOException {
      size(png);
      ByteBuffer all = ByteBuffer.wrap(png);
      int at = 33;

      while (at <= png.length - 12) {
         int length = all.getInt(at);
         if (length < 0 || length > png.length - at - 12) {
            break;
         }

         if (all.getInt(at + 4) == 1950701684) {
            String text = new String(png, at + 8, length, StandardCharsets.ISO_8859_1);
            if (text.startsWith("Uranium\u0000")) {
               return text.substring("Uranium\u0000".length());
            }
         }

         at += length + 12;
      }

      return "";
   }

   public static byte[] bare(byte[] png) throws IOException {
      size(png);
      ByteBuffer all = ByteBuffer.wrap(png);
      ByteBuffer kept = ByteBuffer.allocate(png.length).put(png, 0, 8);
      int at = 8;

      while (at <= png.length - 12) {
         int length = all.getInt(at);
         if (length < 0 || length > png.length - at - 12) {
            break;
         }

         int kind = all.getInt(at + 4);
         if (kind == 1229472850 || kind == 1347179589 || kind == 1951551059 || kind == 1229209940 || kind == 1229278788) {
            kept.put(png, at, length + 12);
         }

         at += length + 12;
         if (kind == 1229278788) {
            return Arrays.copyOf(kept.array(), kept.position());
         }
      }

      throw new IOException("This PNG picture is cut off");
   }

   public static PictureFile.Size size(byte[] png) throws IOException {
      ByteBuffer start = ByteBuffer.wrap(png);
      if (png.length >= 24 && start.getLong(0) == -8552249625308161526L && start.getInt(12) == 1229472850) {
         return new PictureFile.Size(start.getInt(16), start.getInt(20));
      } else {
         throw new IOException("This is no PNG picture");
      }
   }

   public record Size(int width, int height) {
   }
}
