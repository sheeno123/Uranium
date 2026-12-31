package dev.uranium.client.menu.data;

import dev.uranium.Uranium;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import org.jetbrains.annotations.Nullable;

public final class Outfit {
   private static final String HEADER = " What you have put on in Uranium's menus. Only you can see it.";
   private static final String SKIN = "skin";
   private static final String CAPE = "cape";
   private static final String ARMS = "arms";
   private static final String SLIM = "slim";
   private static final String CLASSIC = "classic";
   private final Path file;
   private Outfit.Piece skin = Outfit.Piece.ACCOUNT;
   private Outfit.Piece cape = Outfit.Piece.ACCOUNT;
   private @Nullable Boolean slim;

   private Outfit(Path file) {
      this.file = file;
   }

   public static Outfit read(Path file) {
      Outfit result = new Outfit(file);
      if (!Files.exists(file)) {
         return result;
      }

      Properties lines = new Properties();

      try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
         lines.load(reader);
      } catch (IOException | IllegalArgumentException e) {
         Uranium.LOGGER.warn("Could not read {}, the player wears what the account wears", file, e);
         return result;
      }

      Outfit.Piece skin = Outfit.Piece.read(lines.getProperty("skin"));
      result.skin = skin.source == Outfit.Source.IMPORTED ? skin : Outfit.Piece.ACCOUNT;
      result.cape = Outfit.Piece.read(lines.getProperty("cape"));
      String arms = lines.getProperty("arms");
      result.slim = "slim".equals(arms) ? Boolean.TRUE : ("classic".equals(arms) ? Boolean.FALSE : null);
      return result;
   }

   private void save() {
      Properties lines = new Properties();
      lines.setProperty("skin", this.skin.write());
      lines.setProperty("cape", this.cape.write());
      if (this.slim != null) {
         lines.setProperty("arms", this.slim ? "slim" : "classic");
      }

      try {
         Files.createDirectories(this.file.getParent());

         try (Writer writer = Files.newBufferedWriter(this.file, StandardCharsets.UTF_8)) {
            lines.store(writer, " What you have put on in Uranium's menus. Only you can see it.");
         }
      } catch (IOException e) {
         Uranium.LOGGER.warn("Could not save what the player wears", e);
      }
   }

   public Outfit.Piece skin() {
      return this.skin;
   }

   public Outfit.Piece cape() {
      return this.cape;
   }

   public @Nullable Boolean slim() {
      return this.slim;
   }

   public void wearSkin(Outfit.Piece piece) {
      this.skin = piece;
      this.slim = null;
      this.save();
   }

   public void wearCape(Outfit.Piece piece) {
      this.cape = piece;
      this.save();
   }

   public void setSlim(@Nullable Boolean slim) {
      this.slim = slim;
      this.save();
   }

   public boolean isAccount() {
      return this.skin.source == Outfit.Source.ACCOUNT && this.cape.source == Outfit.Source.ACCOUNT && this.slim == null;
   }

   public record Piece(Outfit.Source source, String name) {
      public static final Outfit.Piece ACCOUNT = new Outfit.Piece(Outfit.Source.ACCOUNT, "");
      public static final Outfit.Piece NONE = new Outfit.Piece(Outfit.Source.NONE, "");
      public static final Outfit.Piece URANIUM = new Outfit.Piece(Outfit.Source.URANIUM, "");
      private static final String IMPORTED = "imported:";
      private static final String OFFICIAL = "official:";

      public static Outfit.Piece official(String id) {
         return new Outfit.Piece(Outfit.Source.OFFICIAL, id);
      }

      public static Outfit.Piece imported(String name) {
         return new Outfit.Piece(Outfit.Source.IMPORTED, name);
      }

      private String write() {
         return switch (this.source) {
            case ACCOUNT -> "account";
            case NONE -> "none";
            case URANIUM -> "uranium";
            case OFFICIAL -> "official:" + this.name;
            case IMPORTED -> "imported:" + this.name;
         };
      }

      private static Outfit.Piece read(@Nullable String text) {
         if (text == null) {
            return ACCOUNT;
         }

         if (text.startsWith("official:")) {
            String id = text.substring("official:".length());
            return OfficialCape.byId(id) == null ? ACCOUNT : official(id);
         }

         Outfit.Piece var10000;
         if (text.startsWith("imported:")) {
            var10000 = imported(text.substring("imported:".length()));
         } else {
            switch (text) {
               case "none":
                  var10000 = NONE;
                  break;
               case "uranium":
                  var10000 = URANIUM;
                  break;
               default:
                  var10000 = ACCOUNT;
            }
         }

         return var10000;
      }
   }

   public enum Source {
      ACCOUNT,
      NONE,
      URANIUM,
      OFFICIAL,
      IMPORTED;
   }
}
