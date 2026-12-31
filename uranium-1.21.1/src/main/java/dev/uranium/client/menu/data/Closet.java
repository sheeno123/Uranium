package dev.uranium.client.menu.data;

import dev.uranium.Uranium;
import dev.uranium.client.menu.widget.SkinPictures;
import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

public final class Closet {
   private static final String ENDING = ".png";
   private static final int LONGEST_NAME = 18;
   private static final int MOST_BYTES = 2097152;
   private static final Pattern STRANGE = Pattern.compile("[^\\p{L}\\p{N}_ -]");
   private static final Pattern FORBIDDEN = Pattern.compile("(?i)con|prn|aux|nul|com\\d|lpt\\d");
   private final Path folder;
   private final Closet.Shape shape;
   private final String nameless;

   public Closet(Path folder, Closet.Shape shape, String nameless) {
      this.folder = folder;
      this.shape = shape;
      this.nameless = nameless;
   }

   public List<String> names() {
      List<String> names = new ArrayList<>();
      if (Files.isDirectory(this.folder)) {
         try (DirectoryStream<Path> files = Files.newDirectoryStream(this.folder, "*.png")) {
            for (Path file : files) {
               String name = file.getFileName().toString();
               name = name.substring(0, name.length() - ".png".length());
               if (PictureFile.exists(file) && !STRANGE.matcher(name).find()) {
                  names.add(name);
               }
            }
         } catch (IOException e) {
            Uranium.LOGGER.warn("Could not look into {}", this.folder, e);
         }
      }

      names.sort(String.CASE_INSENSITIVE_ORDER);
      return names;
   }

   public boolean has(String name) {
      return PictureFile.exists(this.file(name));
   }

   public byte[] read(String name) throws IOException {
      return this.check(this.file(name));
   }

   public String add(Path picture) throws IOException {
      return this.keep(picture.getFileName().toString(), this.check(picture), false);
   }

   public String add(String called, byte[] bytes) throws IOException {
      this.check(bytes);
      return this.keep(called, bytes, true);
   }

   private String keep(String called, byte[] bytes, boolean once) throws IOException {
      Files.createDirectories(this.folder);
      String wanted = this.nameFor(called);
      String name = wanted;

      for (int number = 2; Files.exists(this.file(name)); number++) {
         if (once && this.has(name) && Files.size(this.file(name)) == bytes.length && Arrays.equals(Files.readAllBytes(this.file(name)), bytes)) {
            return name;
         }

         String ending = " " + number;
         name = wanted.substring(0, Math.min(wanted.length(), 18 - ending.length())).stripTrailing() + ending;
      }

      Files.write(this.file(name), bytes);
      return name;
   }

   public void remove(String name) throws IOException {
      Files.deleteIfExists(this.file(name));
   }

   private byte[] check(Path file) throws IOException {
      long bytes = Files.size(file);
      if (bytes > 2097152L) {
         throw new IOException("The file is too large: " + bytes + " bytes");
      }

      byte[] png = Files.readAllBytes(file);
      this.check(png);
      return png;
   }

   private void check(byte[] png) throws IOException {
      if (png.length > 2097152) {
         throw new IOException("The picture is too large: " + png.length + " bytes");
      }

      PictureFile.Size size = PictureFile.size(png);
      if (!this.shape.fits(size.width(), size.height())) {
         throw new Closet.WrongShapeException(size.width(), size.height());
      }
   }

   private Path file(String name) {
      Path file = this.folder.resolve(STRANGE.matcher(name).replaceAll("") + ".png");
      return file.normalize();
   }

   private String nameFor(String file) {
      int ending = file.toLowerCase(Locale.ROOT).endsWith(".png") ? ".png".length() : 0;
      String name = STRANGE.matcher(file.substring(0, file.length() - ending)).replaceAll("").strip();
      int length = Math.min(name.length(), 18);
      if (length > 0 && length < name.length() && Character.isHighSurrogate(name.charAt(length - 1))) {
         length--;
      }

      name = name.substring(0, length).stripTrailing();
      return !name.isEmpty() && !FORBIDDEN.matcher(name).matches() ? name : this.nameless;
   }

   @FunctionalInterface
   public interface Shape {
      Closet.Shape SKIN = SkinPictures::isSkin;
      Closet.Shape CAPE = SkinPictures::isCape;

      boolean fits(int var1, int var2);
   }

   public static final class WrongShapeException extends IOException {
      private WrongShapeException(int width, int height) {
         super("A picture of " + width + " x " + height + " does not fit");
      }
   }
}
