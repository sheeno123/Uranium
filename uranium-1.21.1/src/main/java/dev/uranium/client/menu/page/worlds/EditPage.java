package dev.uranium.client.menu.page.worlds;

import dev.uranium.Uranium;
import dev.uranium.client.menu.layout.Arrangement;
import dev.uranium.client.menu.layout.Rows;
import dev.uranium.client.menu.page.Buttons;
import dev.uranium.client.menu.page.Make;
import dev.uranium.client.menu.page.Page;
import dev.uranium.client.menu.page.Words;
import dev.uranium.client.menu.widget.MenuItem;
import dev.uranium.client.menu.widget.Sound;
import dev.uranium.client.menu.widget.TextField;
import dev.uranium.client.menu.widget.Widget;
import java.io.IOException;
import java.util.List;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.EditWorldScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.world.level.storage.LevelSummary;

public final class EditPage extends Page {
   private static final int LONGEST_NAME = 32;
   private static final int FULL_BAR = 24;
   private final EditWorldScreen original;
   private final SelectWorldScreen worlds;
   private String name;

   public EditPage(EditWorldScreen original, SelectWorldScreen worlds) {
      super("uranium.world", "selectWorld.edit.title", worlds);
      this.original = original;
      this.worlds = worlds;
      Buttons.of(original);
      this.name = original.nameEdit.getValue();
   }

   @Override
   protected Screen vanilla() {
      return this.original;
   }

   @Override
   protected Arrangement content() {
      List<Widget> rows = List.of(
         new TextField(
               "uranium.world.name", Words.of("uranium.world.name", "selectWorld.enterName"), this.name, 32, "", TextField::isVisible, name -> this.name = name
            )
            .fullAt(24),
         Make.link("uranium.world.backup", "selectWorld.edit.backup", this::backUp),
         Make.link("uranium.world.reset_icon", "selectWorld.edit.resetIcon", this::resetIcon),
         Make.link("uranium.world.folder", "selectWorld.edit.openFolder", () -> this.press("selectWorld.edit.openFolder")),
         Make.link("uranium.world.backup_folder", "selectWorld.edit.backupFolder", () -> this.press("selectWorld.edit.backupFolder")),
         Make.link("uranium.world.optimize", "selectWorld.edit.optimize", () -> this.press("selectWorld.edit.optimize")),
         Make.link("uranium.world.recreate", "selectWorld.recreate", this::recreate)
      );
      return new Rows(rows);
   }

   @Override
   protected List<MenuItem> footer() {
      return List.of(
         new MenuItem("save", Words.of("uranium.world.save", "selectWorld.edit.save"), this::save),
         new MenuItem("cancel", CommonComponents.GUI_CANCEL.getString(), () -> this.goBack())
      );
   }

   private void press(String button) {
      this.menu.play(Sound.OPEN);
      Buttons.press(this.original, button);
   }

   private void save() {
      if (this.name.isBlank()) {
         this.menu.refuse(Words.ours("uranium.world.name.missing"));
      } else {
         this.menu.play(Sound.PRESS);
         this.original.nameEdit.setValue(this.name);
         this.original.onRename(this.name);
      }
   }

   @Override
   public void onClose() {
      this.original.onClose();
   }

   private void backUp() {
      if (EditWorldScreen.makeBackupAndShowToast(this.original.levelAccess)) {
         this.menu.play(Sound.ON);
         this.menu.notice(Words.of("uranium.world.backup.done", "selectWorld.edit.backup"));
      } else {
         this.menu.refuse(I18n.get("selectWorld.edit.backupFailed"));
      }
   }

   private void resetIcon() {
      if (Worlds.resetIcon(this.original.levelAccess)) {
         this.menu.play(Sound.ON);
         this.menu.notice(Words.ours("uranium.world.reset_icon.done"));
      } else {
         this.menu.refuse(Words.ours("uranium.world.reset_icon.none"));
      }
   }

   private void recreate() {
      LevelSummary summary;
      try {
         summary = this.original.levelAccess.getSummary(this.original.levelAccess.getDataTag());
      } catch (IOException | RuntimeException e) {
         Uranium.LOGGER.error("Could not read the world {}", this.original.levelAccess.getLevelId(), e);
         this.menu.refuse(I18n.get("selectWorld.recreate.error.text"));
         return;
      }

      this.menu.play(Sound.OPEN);
      
      try {
         this.original.levelAccess.close();
      } catch (IOException e) {
         Uranium.LOGGER.error("Could not let go of the world {}", summary.getLevelId(), e);
      }

      Worlds.recreate(summary, this.worlds);
   }
}
