package dev.uranium.client.menu.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.Proxy;
import java.net.URI;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.jetbrains.annotations.Nullable;

public final class Mojang {
   private static final int PATIENCE = 8000;
   private static final int MOST_BYTES = 2097152;
   private static final Pattern NAME = Pattern.compile("[A-Za-z0-9_]{1,16}");
   private static final String OWN_PROFILE = "/minecraft/profile";
   private static final String ACTIVE_CAPE = "/minecraft/profile/capes/active";
   private static final Pattern TOKEN = Pattern.compile("[!-~]{16,}");
   private static final Pattern ID = Pattern.compile("[0-9a-f]{32}");
   private static final Pattern TEXTURE = Pattern.compile("https?://textures\\.minecraft\\.net/texture/([0-9A-Za-z]{1,128})");
   private final Mojang.Places places;
   private final Proxy proxy;

   public Mojang(Mojang.Places places, Proxy proxy) {
      this.places = places;
      this.proxy = proxy;
   }

   public static boolean isName(String name) {
      return NAME.matcher(name).matches();
   }

   public Mojang.Look lookOf(String name) throws Mojang.ProblemException {
      if (!isName(name)) {
         throw new Mojang.ProblemException(Mojang.Problem.NOBODY, "Not a name", null);
      }

      JsonObject player = this.ask(this.places.services + "/minecraft/profile/lookup/name/" + name);
      String id = text(player, "id").replace("-", "");
      if (!ID.matcher(id).matches()) {
         throw new Mojang.ProblemException(Mojang.Problem.BROKEN, "An id that is none", null);
      }

      JsonObject profile = this.ask(this.places.sessions + "/session/minecraft/profile/" + id);

      try {
         for (JsonElement property : profile.getAsJsonArray("properties")) {
            if (text(property.getAsJsonObject(), "name").equals("textures")) {
               return look(text(player, "name"), text(property.getAsJsonObject(), "value"));
            }
         }
      } catch (IllegalStateException | IllegalArgumentException | NullPointerException | ClassCastException | JsonParseException e) {
         throw new Mojang.ProblemException(Mojang.Problem.BROKEN, "A profile that cannot be read", e);
      }

      throw new Mojang.ProblemException(Mojang.Problem.NO_SKIN, "No textures", null);
   }

   private static Mojang.Look look(String name, String packed) throws Mojang.ProblemException {
      JsonObject all = JsonParser.parseString(new String(Base64.getDecoder().decode(packed), StandardCharsets.UTF_8))
         .getAsJsonObject()
         .getAsJsonObject("textures");
      JsonObject skin = all == null ? null : all.getAsJsonObject("SKIN");
      if (skin == null) {
         throw new Mojang.ProblemException(Mojang.Problem.NO_SKIN, "Only one of the game's own", null);
      }

      JsonObject metadata = skin.getAsJsonObject("metadata");
      return new Mojang.Look(name, texture(text(skin, "url")), metadata != null && text(metadata, "model").equals("slim"));
   }

   private static String texture(String address) throws Mojang.ProblemException {
      Matcher matcher = TEXTURE.matcher(address);
      if (!matcher.matches()) {
         throw new Mojang.ProblemException(Mojang.Problem.BROKEN, "A picture that is somewhere else", null);
      } else {
         return matcher.group(1);
      }
   }

   public byte[] picture(String texture) throws Mojang.ProblemException {
      return this.get(this.places.textures + texture);
   }

   public Mojang.Account account(String token) throws Mojang.ProblemException {
      return accountIn(this.signedIn("GET", "/minecraft/profile", token, null, null));
   }

   public Mojang.Account wearSkin(String token, byte[] png, boolean slim) throws Mojang.ProblemException {
      String border = "uranium" + Long.toHexString(ThreadLocalRandom.current().nextLong());
      byte[] before = ("--"
            + border
            + "\r\nContent-Disposition: form-data; name=\"variant\"\r\n\r\n"
            + (slim ? "slim" : "classic")
            + "\r\n--"
            + border
            + "\r\nContent-Disposition: form-data; name=\"file\"; filename=\"skin.png\"\r\nContent-Type: image/png\r\n\r\n")
         .getBytes(StandardCharsets.US_ASCII);
      byte[] after = ("\r\n--" + border + "--\r\n").getBytes(StandardCharsets.US_ASCII);
      byte[] body = ByteBuffer.allocate(before.length + png.length + after.length).put(before).put(png).put(after).array();
      return this.changed(token, this.signedIn("POST", "/minecraft/profile/skins", token, "multipart/form-data; boundary=" + border, body));
   }

   public Mojang.Account wearCape(String token, String id) throws Mojang.ProblemException {
      JsonObject wanted = new JsonObject();
      wanted.addProperty("capeId", id);
      return this.changed(
         token, this.signedIn("PUT", "/minecraft/profile/capes/active", token, "application/json", wanted.toString().getBytes(StandardCharsets.UTF_8))
      );
   }

   public Mojang.Account wearNoCape(String token) throws Mojang.ProblemException {
      return this.changed(token, this.signedIn("DELETE", "/minecraft/profile/capes/active", token, null, null));
   }

   private Mojang.Account changed(String token, byte[] answer) throws Mojang.ProblemException {
      try {
         return accountIn(answer);
      } catch (Mojang.ProblemException e) {
         return this.account(token);
      }
   }

   private static Mojang.Account accountIn(byte[] body) throws Mojang.ProblemException {
      JsonObject profile = json(body);

      try {
         String skin = "";

         for (JsonElement element : profile.getAsJsonArray("skins")) {
            if (isActive(element.getAsJsonObject())) {
               skin = texture(text(element.getAsJsonObject(), "url"));
            }
         }

         String worn = "";
         List<Mojang.OwnedCape> capes = new ArrayList<>();
         JsonArray all = profile.getAsJsonArray("capes");

         for (JsonElement element : all == null ? new JsonArray() : all) {
            JsonObject cape = element.getAsJsonObject();
            Mojang.OwnedCape owned = new Mojang.OwnedCape(text(cape, "id"), text(cape, "alias"), texture(text(cape, "url")), isActive(cape));
            capes.add(owned);
            worn = owned.isWorn ? owned.texture : worn;
         }

         return new Mojang.Account(skin, worn, List.copyOf(capes));
      } catch (IllegalStateException | NullPointerException | ClassCastException e) {
         throw new Mojang.ProblemException(Mojang.Problem.BROKEN, "An account that cannot be read", e);
      }
   }

   private static boolean isActive(JsonObject piece) {
      return text(piece, "state").equals("ACTIVE");
   }

   private byte[] signedIn(String method, String path, String token, @Nullable String kind, byte @Nullable [] body) throws Mojang.ProblemException {
      if (!TOKEN.matcher(token).matches()) {
         throw new Mojang.ProblemException(Mojang.Problem.SIGNED_OUT, "Nobody is signed in", null);
      }

      Mojang.Answer answer = this.send(method, this.places.services + path, token, kind, body);
      if (answer.status >= 200 && answer.status < 300) {
         return answer.body;
      }

      throw new Mojang.ProblemException(switch (answer.status) {
         case 400, 403, 404, 413, 415 -> Mojang.Problem.REFUSED;
         case 401 -> Mojang.Problem.SIGNED_OUT;
         case 429 -> Mojang.Problem.TOO_MANY;
         default -> Mojang.Problem.BROKEN;
      }, method + " " + path + ": status " + answer.status, null);
   }

   private JsonObject ask(String address) throws Mojang.ProblemException {
      return json(this.get(address));
   }

   private static JsonObject json(byte[] body) throws Mojang.ProblemException {
      try {
         return JsonParser.parseString(new String(body, StandardCharsets.UTF_8)).getAsJsonObject();
      } catch (JsonParseException | IllegalStateException e) {
         throw new Mojang.ProblemException(Mojang.Problem.BROKEN, "Not what was asked for", e);
      }
   }

   private static String text(JsonObject object, String key) {
      JsonElement value = object.get(key);
      return value != null && value.isJsonPrimitive() ? value.getAsString() : "";
   }

   private byte[] get(String address) throws Mojang.ProblemException {
      Mojang.Answer answer = this.send("GET", address, null, null, null);
      if (answer.status == 200) {
         return answer.body;
      }

      throw new Mojang.ProblemException(switch (answer.status) {
         case 204, 400, 404 -> Mojang.Problem.NOBODY;
         case 429 -> Mojang.Problem.TOO_MANY;
         default -> Mojang.Problem.BROKEN;
      }, "Status " + answer.status, null);
   }

   private Mojang.Answer send(String method, String address, @Nullable String token, @Nullable String kind, byte @Nullable [] sent) throws Mojang.ProblemException {
      try {
         HttpURLConnection connection = (HttpURLConnection)URI.create(address).toURL().openConnection(this.proxy);
         connection.setConnectTimeout(8000);
         connection.setReadTimeout(8000);
         connection.setInstanceFollowRedirects(false);
         connection.setUseCaches(false);
         connection.setRequestMethod(method);
         if (token != null) {
            connection.setRequestProperty("Authorization", "Bearer " + token);
         }

         if (sent != null) {
            connection.setRequestProperty("Content-Type", kind);
            connection.setDoOutput(true);
            connection.setFixedLengthStreamingMode(sent.length);

            try (OutputStream stream = connection.getOutputStream()) {
               stream.write(sent);
            }
         }

         int status = connection.getResponseCode();

         try (InputStream stream = status < 400 ? connection.getInputStream() : connection.getErrorStream()) {
            byte[] body = stream == null ? new byte[0] : stream.readNBytes(2097153);
            if (body.length > 2097152) {
               throw new Mojang.ProblemException(Mojang.Problem.BROKEN, "Far too long an answer", null);
            } else {
               return new Mojang.Answer(status, body);
            }
         }
      } catch (Mojang.ProblemException e) {
         throw e;
      } catch (IOException e) {
         throw new Mojang.ProblemException(Mojang.Problem.OFFLINE, e.toString(), e);
      }
   }

   public record Account(String skin, String cape, List<Mojang.OwnedCape> capes) {
   }

   private record Answer(int status, byte[] body) {
   }

   public record Look(String name, String skin, boolean slim) {
   }

   public record OwnedCape(String id, String name, String texture, boolean isWorn) {
   }

   public record Places(String services, String sessions, String textures) {
      public static final Mojang.Places REAL = new Mojang.Places(
         "https://api.minecraftservices.com", "https://sessionserver.mojang.com", "https://textures.minecraft.net/texture/"
      );
   }

   public enum Problem {
      NOBODY,
      NO_SKIN,
      OFFLINE,
      TOO_MANY,
      SIGNED_OUT,
      REFUSED,
      BROKEN;
   }

   public static final class ProblemException extends IOException {
      private final Mojang.Problem problem;

      ProblemException(Mojang.Problem problem, String details, @Nullable Throwable cause) {
         super(problem + ": " + details, cause);
         this.problem = problem;
      }

      public Mojang.Problem problem() {
         return this.problem;
      }
   }
}
