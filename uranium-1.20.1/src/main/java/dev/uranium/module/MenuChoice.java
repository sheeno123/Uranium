package dev.uranium.module;

import dev.uranium.Uranium;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Properties;

public final class MenuChoice {
   public static final String PART = "menus.replace_vanilla_screens";
   static final String LINE = "menus.style";
   private static final String HEADER = "# What you chose in the game. It wins over uranium.properties, which can come from a modpack.\n";
   private final Path file;
   private final Choices choices;
   private Boolean player;

   private MenuChoice(Path file, Choices choices) {
      this.file = file;
      this.choices = choices;
   }

   static MenuChoice read(Path settings, Choices choices) {
      MenuChoice result = new MenuChoice(settings.resolveSibling("uranium-player.properties"), choices);
      if (Files.exists(result.file)) {
         Properties properties = new Properties();

         try (Reader reader = Files.newBufferedReader(result.file, StandardCharsets.UTF_8)) {
            properties.load(reader);
            result.player = uranium(properties.getProperty("menus.style", ""));
         } catch (IOException | IllegalArgumentException e) {
            Uranium.LOGGER.warn("Could not read {}, the menus are chosen by uranium.properties", result.file, e);
         }
      }

      return result;
   }

   static Boolean uranium(String style) {
      return switch (style.trim()) {
         case "uranium" -> true;
         case "minecraft" -> false;
         default -> null;
      };
   }

   public boolean isUranium() {
      if (this.player != null) {
         return this.player;
      }

      Boolean pack = this.choices.menuStyle();
      return !Boolean.FALSE.equals(this.choices.get("menus.replace_vanilla_screens")) && (pack == null || pack);
   }

   boolean playerWantsUranium() {
      return Boolean.TRUE.equals(this.player);
   }

   public void choose(boolean uranium) throws IOException {
      this.player = uranium;
      Files.createDirectories(this.file.getParent());
      Path temporary = this.file.resolveSibling(this.file.getFileName() + ".tmp");
      Files.writeString(
         temporary,
         "# What you chose in the game. It wins over uranium.properties, which can come from a modpack.\nmenus.style="
            + (uranium ? "uranium" : "minecraft")
            + "\n",
         StandardCharsets.UTF_8
      );
      Files.move(temporary, this.file, StandardCopyOption.REPLACE_EXISTING);
   }
}
