package dev.uranium.client.menu.page.options;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Key;
import com.mojang.blaze3d.platform.InputConstants.Type;
import dev.uranium.client.menu.layout.Arrangement;
import dev.uranium.client.menu.page.ConfirmPage;
import dev.uranium.client.menu.page.Page;
import dev.uranium.client.menu.page.Words;
import dev.uranium.client.menu.widget.Heading;
import dev.uranium.client.menu.widget.KeyBind;
import dev.uranium.client.menu.widget.MenuItem;
import dev.uranium.client.menu.widget.Sound;
import dev.uranium.client.menu.widget.Widget;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.controls.KeyBindsScreen;
import dev.uranium.client.menu.page.KeyEvent;
import net.minecraft.network.chat.CommonComponents;
import org.jetbrains.annotations.Nullable;

public final class KeysPage extends Page {
   private static final List<String> FIRST = List.of(KeyMapping.CATEGORY_MOVEMENT, KeyMapping.CATEGORY_INVENTORY, KeyMapping.CATEGORY_GAMEPLAY, KeyMapping.CATEGORY_MULTIPLAYER, KeyMapping.CATEGORY_MISC);
   private static final int SPARKS = 9;
   private final KeyMapping[] all = this.minecraft.options.keyMappings;

   public KeysPage(@Nullable Screen parent) {
      super("uranium.keys", "controls.keybinds.title", parent);
   }

   @Override
   protected Screen vanilla() {
      return new KeyBindsScreen(this.parent, this.minecraft.options);
   }

   @Override
   protected Arrangement content() {
      Map<String, List<KeyMapping>> groups = new LinkedHashMap<>();
      FIRST.forEach(category -> groups.put(category, new ArrayList<>()));
      Arrays.stream(this.all).sorted().forEach(mappingx -> groups.computeIfAbsent(mappingx.getCategory(), category -> new ArrayList<>()));

      for (KeyMapping mapping : this.all) {
         groups.get(mapping.getCategory()).add(mapping);
      }

      List<List<Widget>> columns = new ArrayList<>();
      groups.forEach((category, mappings) -> {
         if (!mappings.isEmpty()) {
            mappings.sort(Comparator.comparingInt(KeyNames::place));
            List<Widget> rows = new ArrayList<>(List.of(new Heading(KeyNames.category(category))));
            mappings.forEach(mappingx -> rows.add(this.row(mappingx)));
            columns.add(rows);
         }
      });
      return Groups.arrange(columns, 15);
   }

   private KeyBind row(KeyMapping mapping) {
      KeyBind row = new KeyBind(
         mapping.getName(), KeyNames.action(mapping), new KeysPage.Setting(mapping, this.all), Words.areOurs() ? Words.ours("uranium.keys.listening") : ""
      );
      row.withTip(() -> this.tip(mapping));
      return row;
   }

   private static List<KeyMapping> conflicts(KeyMapping mapping, KeyMapping[] all) {
      List<KeyMapping> others = new ArrayList<>();
      if (!mapping.isUnbound()) {
         for (KeyMapping other : all) {
            if (other != mapping && mapping.same(other) && (!other.isDefault() || !mapping.isDefault())) {
               others.add(other);
            }
         }
      }

      return others;
   }

   private String tip(KeyMapping mapping) {
      List<KeyMapping> others = conflicts(mapping, this.all);
      if (!others.isEmpty()) {
         return Words.ours("uranium.keys.also", others.stream().map(KeyNames::action).collect(Collectors.joining(", ")));
      } else {
         return mapping.isDefault() ? "" : Words.ours("uranium.keys.default", mapping.getDefaultKey().getDisplayName().getString());
      }
   }

   @Override
   protected void keyChosen(KeyBind bind, Key key) {
      if (key.equals(InputConstants.UNKNOWN)) {
         this.menu.listen(bind);
      } else {
         boolean erase = key.getType() == Type.KEYSYM && key.getValue() == InputConstants.KEY_ESCAPE;
         this.set(bind, erase ? InputConstants.UNKNOWN : key);
      }
   }

   private void set(KeyBind row, Key key) {
      KeyMapping mapping = Arrays.stream(this.all).filter(one -> one.getName().equals(row.id())).findFirst().orElseThrow();
      mapping.setKey(key);
      KeyMapping.resetMapping();
      boolean conflict = !conflicts(mapping, this.all).isEmpty();
      this.menu.changed(row, conflict ? Sound.ERROR : (key.equals(InputConstants.UNKNOWN) ? Sound.OFF : Sound.ON));
      if (!conflict) {
         this.menu.burst(row.right() - 3, row.y() + 4, 9);
      }
   }

   @Override
   protected boolean otherKey(KeyEvent event) {
      if ((event.input() == InputConstants.KEY_DELETE || event.input() == InputConstants.KEY_BACKSPACE) && this.menu.focused() instanceof KeyBind row) {
         this.set(row, Arrays.stream(this.all).filter(one -> one.getName().equals(row.id())).findFirst().orElseThrow().getDefaultKey());
         return true;
      } else {
         return false;
      }
   }

   @Override
   protected List<MenuItem> footer() {
      return List.of(
         new MenuItem("reset", Words.of("uranium.keys.reset", "controls.resetAll"), this::askToReset),
         new MenuItem("done", CommonComponents.GUI_DONE.getString(), () -> this.goBack())
      );
   }

   private void askToReset() {
      this.open(
         new ConfirmPage(
            new ConfirmPage.Question(
               "uranium.keys.reset",
               "controls.resetAll",
               Words.of("uranium.keys", "controls.keybinds.title"),
               Words.areOurs() ? Words.ours("uranium.keys.reset.sentence") : "",
               Words.of("uranium.keys.reset.yes", "controls.reset")
            ),
            this,
            () -> {
               for (KeyMapping mapping : this.all) {
                  mapping.setKey(mapping.getDefaultKey());
               }

               KeyMapping.resetMapping();
               this.minecraft.options.save();
               this.minecraft.setScreen(this);
            }
         )
      );
   }

   @Override
   public void removed() {
      super.removed();
      this.minecraft.options.save();
   }

   private static final class Setting implements KeyBind.Setting {
      private final KeyMapping mapping;
      private final KeyMapping[] all;
      private boolean conflict;

      private Setting(KeyMapping mapping, KeyMapping[] all) {
         this.mapping = mapping;
         this.all = all;
         this.look();
      }

      private void look() {
         this.conflict = !KeysPage.conflicts(this.mapping, this.all).isEmpty();
      }

      @Override
      public String text() {
         this.look();
         return KeyNames.key(this.mapping);
      }

      @Override
      public boolean hasConflict() {
         return this.conflict;
      }
   }
}
