package dev.uranium.client.menu.page.options;

import com.mojang.blaze3d.platform.InputConstants.Key;
import com.mojang.blaze3d.platform.InputConstants.Type;
import dev.uranium.client.menu.page.Words;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.resources.language.I18n;

final class KeyNames {
   private static final Map<String, String> ACTIONS = new LinkedHashMap<>();
   private static final int LEFT = 1;
   private static final int MIDDLE = 2;
   private static final int RIGHT = 3;
   private static final List<String> ORDER = List.copyOf(ACTIONS.keySet());

   private KeyNames() {
   }

   static String action(KeyMapping mapping) {
      String ours = ACTIONS.get(mapping.getName());
      return ours == null ? I18n.get(mapping.getName()) : Words.of(ours, mapping.getName());
   }

   static int place(KeyMapping mapping) {
      int index = ORDER.indexOf(mapping.getName());
      return index < 0 ? ORDER.size() : index;
   }

   static String category(String category) {
      return category.equals(KeyMapping.CATEGORY_MISC) ? Words.of("uranium.keys.other", category) : I18n.get(category);
   }

   static String key(KeyMapping mapping) {
      String name = mapping.getTranslatedKeyMessage().getString();
      if (!Words.areOurs()) {
         return name;
      } else if (mapping.isUnbound()) {
         return I18n.get("uranium.keys.none");
      } else {
         Key key = mapping.getKey();
         if (key.getType() == Type.MOUSE) {
            return I18n.get("uranium.keys.mouse", mouseNumber(key.getValue()));
         } else {
            return name.endsWith(" Arrow")
               ? name.substring(0, name.length() - " Arrow".length())
               : name.replaceFirst("^Left (?=.)", "L ").replaceFirst("^Right (?=.)", "R ");
         }
      }
   }

   private static int mouseNumber(int button) {
      return button + 1;
   }

   static {
      ACTIONS.put("key.forward", "uranium.keys.forward");
      ACTIONS.put("key.left", "uranium.keys.left");
      ACTIONS.put("key.back", "uranium.keys.back");
      ACTIONS.put("key.right", "uranium.keys.right");
      ACTIONS.put("key.jump", "uranium.keys.jump");
      ACTIONS.put("key.sneak", "uranium.keys.sneak");
      ACTIONS.put("key.sprint", "uranium.keys.sprint");
      ACTIONS.put("key.inventory", "uranium.keys.inventory");
      ACTIONS.put("key.drop", "uranium.keys.drop");
      ACTIONS.put("key.swapOffhand", "uranium.keys.swap_hands");
      ACTIONS.put("key.attack", "uranium.keys.attack");
      ACTIONS.put("key.use", "uranium.keys.use");
      ACTIONS.put("key.pickItem", "uranium.keys.pick_block");
      ACTIONS.put("key.chat", "uranium.keys.chat");
      ACTIONS.put("key.command", "uranium.keys.command");
      ACTIONS.put("key.playerlist", "uranium.keys.player_list");
      ACTIONS.put("key.uranium.zoom", "key.uranium.zoom");
      ACTIONS.put("key.togglePerspective", "uranium.keys.perspective");
      ACTIONS.put("key.screenshot", "uranium.keys.screenshot");
      ACTIONS.put("key.fullscreen", "uranium.keys.fullscreen");
   }
}
