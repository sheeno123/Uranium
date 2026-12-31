package dev.uranium.client.menu.data;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.jetbrains.annotations.Nullable;

public record OfficialCape(String id, String name, String from, String texture) {
   public static final List<OfficialCape> ALL = List.of(
      new OfficialCape("minecon_2011", "MINECON 2011", "Ticket for MINECON 2011", "953cac8b779fe41383e675ee2b86071a71658f2180f56fbce8aa315ea70e2ed6"),
      new OfficialCape("minecon_2012", "MINECON 2012", "Ticket for MINECON 2012", "a2e8d97ec79100e90a75d369d1b3ba81273c4f82bc1b737e934eed4a854be1b6"),
      new OfficialCape("minecon_2013", "MINECON 2013", "Ticket for MINECON 2013", "153b1a0dfcbae953cdeb6f2c2bf6bf79943239b1372780da44bcbb29273131da"),
      new OfficialCape("minecon_2015", "MINECON 2015", "Visitors of MINECON 2015", "b0cc08840700447322d953a02b965f1d65a13a603bf64b17c803c21446fe1635"),
      new OfficialCape("minecon_2016", "MINECON 2016", "Visitors of MINECON 2016", "e7dfea16dc83c97df01a12fabbd1216359c0cd0ea42f9999b6e97c584963e980"),
      new OfficialCape("founders", "Founder's", "MINECON Live 2019", "99aba02ef05ec6aa4d42db8ee43796d6cd50e4b2954ab29f0caeb85f96bf52a1"),
      new OfficialCape("pan", "Pan", "Free for everybody", "28de4a81688ad18b49e735a273e086c18f1e3966956123ccb574034c06f5d336"),
      new OfficialCape("migrator", "Migrator", "Moved to a Microsoft account", "2340c0e03dd24a11b15a8b33c2a7e9e32abb2051b2481d0ba7defd635ca7a933"),
      new OfficialCape("vanilla", "Vanilla", "Owned Java and Bedrock early", "f9a76537647989f9a0b6d001e320dac591c359e9e61a31f4ce11c88f207f0ad4"),
      new OfficialCape("common", "Common", "Signed in during 2025 and 2026", "5ec930cdd2629c8771655c60eebeb867b4b6559b0e6d3bc71c40c96347fa03f0"),
      new OfficialCape("cherry_blossom", "Cherry Blossom", "Minecraft Live 2023", "afd553b39358a24edfe3b8a9a939fa5fa4faa4d9a9c3d6af8eafb377fa05c2bb"),
      new OfficialCape("15th_anniversary", "15th Anniversary", "15 years of Minecraft", "cd9d82ab17fd92022dbd4a86cde4c382a7540e117fae7b9a2853658505a80625"),
      new OfficialCape("purple_heart", "Purple Heart", "15 years of Minecraft, Twitch", "cb40a92e32b57fd732a00fc325e7afb00a7ca74936ad50d8e860152e482cfbde"),
      new OfficialCape("followers", "Follower's", "15 years of Minecraft, TikTok", "569b7f2a1d00d26f30efe3f9ab9ac817b1e6d35f4f3cfb0324ef2d328223d350"),
      new OfficialCape("mcc_15th_year", "MCC 15th Year", "15 years of Minecraft, MCC", "56c35628fe1c4d59dd52561a3d03bfa4e1a76d397c8b9c476c2f77cb6aebb1df"),
      new OfficialCape(
         "minecraft_experience", "Minecraft Experience", "Villager Rescue event", "7658c5025c77cfac7574aab3af94a46a8886e3b7722a895255fbf22ab8652434"
      ),
      new OfficialCape("moonlight_trail", "Moonlight Trail", "Moonlight Trail event", "fe8a02dfe9e390e44ff33d69feef9d3943f76d3901015bbd50f0b67722d288bd"),
      new OfficialCape("mojang_office", "Mojang Office", "The Garden Awakens party", "5c29410057e32abec02d870ecb52ec25fb45ea81e785a7854ae8429d7236ca26"),
      new OfficialCape("home", "Home", "A Minecraft Movie, Twitch", "1de21419009db483900da6298a1e6cbf9f1bc1523a0dcdc16263fab150693edd"),
      new OfficialCape("menace", "Menace", "A Minecraft Movie, TikTok", "dbc21e222528e30dc88445314f7be6ff12d3aeebc3c192054fba7e3b3f8c77b1"),
      new OfficialCape("yearn", "Yearn", "A Minecraft Movie, live event", "308b32a9e303155a0b4262f9e5483ad4a22e3412e84fe8385a0bdd73dc41fa89"),
      new OfficialCape("copper", "Copper", "The Copper Age challenge", "5e6f3193e74cd16cdd6637d9bae5484e3a37ff2a14c2d157c659a07810b1bdca"),
      new OfficialCape("zombie_horse", "Zombie Horse", "Mounts of Mayhem challenge", "a3f6e4f14801f3ea55e3d95b9b4ef3b5e8802d947f669de93d6ec4b9354a436b"),
      new OfficialCape("crafter", "Crafter", "TwitchCon Rotterdam 2026", "479eacefa3cdd7aca94207f36c0dd449653ddf259daf40544a5866baf05eee22"),
      new OfficialCape("builder", "Builder", "Twitch and TikTok, 2026", "2c579968c64c1719740fd8c2a451461879b238002574fce48f7d1a7c36a1c7d4"),
      new OfficialCape("twisted", "Twisted", "For a pre-order", "24aafc451aa2cc34ddc7265211678585c0ef4da4d32edb75ecec1bd8b5408381"),
      new OfficialCape("aurora", "Aurora", "TikTok and Twitch streams", "7c418dfbd37412a55e9f1425c9807a591ad10cf71b1edb576a587be9114c277f"),
      new OfficialCape("snow_golem", "Snow Golem", "With a code", "8ceca07cadf7ab8ece2cb9506f440ea3c69c28f6e0aec1c01b7c0e995ab40295"),
      new OfficialCape("pounce", "Pounce", "Snowball Showdown, Foxes", "68132f1cd400305b4f8e96657cafb8b3449aefd22cb543061a9854c80a9b51e0"),
      new OfficialCape("winter_wings", "Winter Wings", "Snowball Showdown, Allays", "1c4803aeca9de2a7a493a400313d084db932e2a5f512461cbc2e5586850b55a0"),
      new OfficialCape("cold_shoulder", "Cold Shoulder", "Snowball Showdown, Frostbites", "55032453be4d78f15d16b12c39147fbf904a25c026e977173eb16d095d81eb9b"),
      new OfficialCape("hero", "Hero", "Signed in until the end of 2026", "bb384a1079b9a6f2811520c7991b6e8150d02e5a96457e44509e30822f72f38e"),
      new OfficialCape("mojang_studios", "Mojang Studios", "Staff of Mojang Studios", "9e507afc56359978a3eb3e32367042b853cddd0995d17d0da995662913fb00f7"),
      new OfficialCape("mojang", "Mojang", "Staff of Mojang", "5786fe99be377dfb6858859f926c4dbc995751e91cee373468c5fbf4865e7151"),
      new OfficialCape("mojang_classic", "Mojang Classic", "Staff of Mojang, the first one", "8f120319222a9f4a104e2f5cb97b2cda93199a2ee9e1585cb8d09d6f687cb761"),
      new OfficialCape("realms_mapmaker", "Realms MapMaker", "Makers of maps for Realms", "17912790ff164b93196f08ba71d0e62129304776d0f347334f8a6eae509f8a56"),
      new OfficialCape("moderator", "Moderator", "Moderators of the bug tracker", "ae677f7d98ac70a533713518416df4452fe5700365c09cf45d0d156ea9396551"),
      new OfficialCape("translator", "Translator", "Translators of Minecraft", "1bf91499701404e21bd46b0191d63239a4ef76ebde88d27e4d430ac211df681e"),
      new OfficialCape(
         "chinese_translator", "Chinese Translator", "Translators of Minecraft", "2262fb1d24912209490586ecae98aca8500df3eff91f2a07da37ee524e7e3cb6"
      ),
      new OfficialCape("cobalt", "Cobalt", "Winners in the game Cobalt", "ca35c56efe71ed290385f4ab5346a1826b546a54d519e6a3ff01efa01acce81"),
      new OfficialCape("scrolls_champion", "Scrolls Champion", "Best players of Scrolls", "3efadf6510961830f9fcc077f19b4daf286d502b5f5aafbd807c7bbffcaca245"),
      new OfficialCape(
         "millionth_customer", "Millionth Customer", "Bought the millionth copy", "70efffaf86fe5bc089608d3cb297d3e276b9eb7a8f9f2fe6659c23a2d8b18edf"
      ),
      new OfficialCape("prismarine", "Prismarine", "Given to one player", "d8f8d13a1adf9636a16c31d47f3ecc9bb8d8533108aa5ad2a01b13b1a0c55eac"),
      new OfficialCape("turtle", "Turtle", "Given to one player", "5048ea61566353397247d2b7d946034de926b997d5e66c86483dfb1e031aee95"),
      new OfficialCape("snowman", "Snowman", "Given to one player", "23ec737f18bfe4b547c95935fc297dd767bb84ee55bfd855144d279ac9bfd9fe"),
      new OfficialCape("spade", "Spade", "Given to one player", "2e002d5e1758e79ba51d08d92a0f3a95119f2f435ae7704916507b6c565a7da8"),
      new OfficialCape("birthday", "Birthday", "Given to one player", "2056f2eebd759cce93460907186ef44e9192954ae12b227d817eb4b55627a7fc"),
      new OfficialCape("valentine", "Valentine", "Given to two players", "e578ef995fabcf0a94768f9651ac3aaba30c59ef85d2438e9b3e0cc1d810652b"),
      new OfficialCape("db", "dB", "Given to one player", "bcfbe84c6542a4a5c213c1cacf8979b5e913dcb4ad783a8b80e3c4a7d5c8bdac"),
      new OfficialCape("cheapsh0ts", "Cheapsh0t's", "Given to one player", "ca29f5dd9e94fb1748203b92e36b66fda80750c87ebc18d6eafdb0e28cc1d05f"),
      new OfficialCape("oxeye", "Oxeye", "Given to one player", "7706b5f5fc90329691e59277dcc66ba20572219fa8e5da472afd5235fad12cc8"),
      new OfficialCape("blueprint", "Blueprint", "Given to one player", "fdcf48f01ec480d1d7cbec27f7ddce48c9da2be6724641109444dae58d4cd013"),
      new OfficialCape("bacon", "Bacon", "Given out for a short time", "fd14214cd8073059e93d9c626260f5df85e5a959181537119df56cadaf5002cc")
   );
   private static final Pattern TEXTURE = Pattern.compile("[0-9a-f]{50,64}");
   private static final Map<String, OfficialCape> BY_ID = new LinkedHashMap<>();

   public static @Nullable OfficialCape byId(String id) {
      OfficialCape cape = BY_ID.get(id);
      return cape == null && TEXTURE.matcher(id).matches() ? new OfficialCape(id, "Cape", "", id) : cape;
   }

   public static OfficialCape of(String texture, String alias) {
      for (OfficialCape cape : ALL) {
         if (cape.texture.equals(texture)) {
            return cape;
         }
      }

      return new OfficialCape(texture, alias, "", texture);
   }

   static {
      for (OfficialCape cape : ALL) {
         BY_ID.put(cape.id, cape);
      }
   }
}
