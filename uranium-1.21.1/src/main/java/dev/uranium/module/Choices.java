package dev.uranium.module;

import dev.uranium.Uranium;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.TreeMap;

public final class Choices {
   private static final String HEADER = "# Uranium. One line per optimization you want to force on or off, for example:\n#   terrain.draw_lists=false\n# Anything not listed is chosen automatically. Changes apply the next time the game starts.\n#\n# For the menus:\n#   menus.style=minecraft                  Minecraft's own menus, until the player chooses others in the video settings\n#   menus.replace_vanilla_screens=false    the same, and ours are not even loaded\n#   menus.animation=false                  nothing moves in ours\n#\n# fog=false    no haze in the distance\n# boss_fog=false    no thick fog during the fight with the dragon\n# fullbright=true    full light everywhere\n# gui.size=250    size of the GUI in percent, for sizes between the whole ones in options.txt\n# shaders=true    Uranium's own shaders\n# distant=true    land far beyond the loaded chunks\n# distant.range=16384    how far distant land reaches, in blocks\n# distant.waves=false    no waves on the water of distant land\n# distant.processor=50    how much of the processor may work on it, in percent\n# uranium.timers=true    measures every pass of a frame and writes files into the folder uranium-timers\n";
   private final Path file;
   private static final Set<String> NUMBERS = Set.of("distant.pixels", "distant.processor", "distant.range", "gui.size");
   private final Map<String, Boolean> lines = new TreeMap<>();
   private final Map<String, Integer> numbers = new TreeMap<>();
   private Boolean menuStyle;
   private boolean unreadable;

   private Choices(Path file) {
      this.file = file;
   }

   static Choices read(Path file) {
      Choices result = new Choices(file);
      if (!Files.exists(file)) {
         return result;
      }

      Properties properties = new Properties();

      try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
         properties.load(reader);
      } catch (IOException | IllegalArgumentException e) {
         Uranium.LOGGER.warn("Could not read {}, using the automatic choice for everything", file, e);
         result.unreadable = true;
         return result;
      }

      for (String name : properties.stringPropertyNames()) {
         String value = properties.getProperty(name).trim();
         if (value.equals("true") || value.equals("false")) {
            result.lines.put(name, Boolean.valueOf(value));
         } else if (NUMBERS.contains(name) && value.matches("\\d{1,9}")) {
            result.numbers.put(name, Integer.valueOf(value));
         } else if (name.equals("menus.style") && MenuChoice.uranium(value) != null) {
            result.menuStyle = MenuChoice.uranium(value);
         } else {
            Uranium.LOGGER
               .warn(
                  "{}: {} must be {}, not \"{}\"",
                  new Object[]{
                     file.getFileName(),
                     name,
                     NUMBERS.contains(name) ? "a number" : (name.equals("menus.style") ? "uranium or minecraft" : "true or false"),
                     value
                  }
               );
         }
      }

      return result;
   }

   Boolean menuStyle() {
      return this.menuStyle;
   }

   Boolean get(String name) {
      return this.lines.get(name);
   }

   public boolean get(String name, boolean otherwise) {
      return this.lines.getOrDefault(name, otherwise);
   }

   public int number(String name, int otherwise) {
      return this.numbers.getOrDefault(name, otherwise);
   }

   public void setNumber(String name, int value) throws IOException {
      this.numbers.put(name, value);
      this.write();
   }

   public void set(String name, boolean value, boolean otherwise) throws IOException {
      if (value == otherwise) {
         this.lines.remove(name);
      } else {
         this.lines.put(name, value);
      }

      this.write();
   }

   private void write() throws IOException {
      StringBuilder text = new StringBuilder(
         "# Uranium. One line per optimization you want to force on or off, for example:\n#   terrain.draw_lists=false\n# Anything not listed is chosen automatically. Changes apply the next time the game starts.\n#\n# For the menus:\n#   menus.style=minecraft                  Minecraft's own menus, until the player chooses others in the video settings\n#   menus.replace_vanilla_screens=false    the same, and ours are not even loaded\n#   menus.animation=false                  nothing moves in ours\n#\n# fog=false    no haze in the distance\n# boss_fog=false    no thick fog during the fight with the dragon\n# fullbright=true    full light everywhere\n# gui.size=250    size of the GUI in percent, for sizes between the whole ones in options.txt\n# shaders=true    Uranium's own shaders\n# distant=true    land far beyond the loaded chunks\n# distant.range=16384    how far distant land reaches, in blocks\n# distant.waves=false    no waves on the water of distant land\n# distant.processor=50    how much of the processor may work on it, in percent\n# uranium.timers=true    measures every pass of a frame and writes files into the folder uranium-timers\n"
      );
      this.lines.forEach((line, on) -> text.append(line).append('=').append(on).append('\n'));
      if (this.menuStyle != null) {
         text.append("menus.style").append('=').append(this.menuStyle ? "uranium" : "minecraft").append('\n');
      }

      this.numbers.forEach((line, number) -> text.append(line).append('=').append(number).append('\n'));
      Files.createDirectories(this.file.getParent());
      Path temporary = this.file.resolveSibling(this.file.getFileName() + ".tmp");
      Files.writeString(temporary, text, StandardCharsets.UTF_8);
      if (this.unreadable && Files.exists(this.file)) {
         Path broken = this.file.resolveSibling(this.file.getFileName() + ".broken");

         for (int i = 2; Files.exists(broken); i++) {
            broken = this.file.resolveSibling(this.file.getFileName() + ".broken" + i);
         }

         Files.move(this.file, broken);
      }

      this.unreadable = false;
      Files.move(temporary, this.file, StandardCopyOption.REPLACE_EXISTING);
   }
}
