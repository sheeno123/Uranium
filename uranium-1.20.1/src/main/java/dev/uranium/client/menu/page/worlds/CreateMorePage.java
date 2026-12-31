package dev.uranium.client.menu.page.worlds;

import dev.uranium.client.menu.layout.Arrangement;
import dev.uranium.client.menu.layout.Rows;
import dev.uranium.client.menu.page.Make;
import dev.uranium.client.menu.page.Page;
import dev.uranium.client.menu.page.Swap;
import dev.uranium.client.menu.widget.Sound;
import java.util.List;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.EditGameRulesScreen;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;

final class CreateMorePage extends Page {
   private final CreateWorldScreen original;
   private final WorldCreationUiState world;

   CreateMorePage(CreateWorldScreen original, Screen parent) {
      super("uranium.create.more", "createWorld.tab.more.title", parent);
      this.original = original;
      this.world = original.getUiState();
   }

   @Override
   protected Screen vanilla() {
      return this.original;
   }

   @Override
   protected Arrangement content() {
      return new Rows(
         List.of(
            Make.link("uranium.create.rules", "selectWorld.gameRules", this::rules), Make.link("uranium.create.data_packs", "selectWorld.dataPacks", () -> {
               this.menu.play(Sound.OPEN);
               this.original.openDataPackSelectionScreen(this.world.getSettings().dataConfiguration());
            }), Make.link("uranium.create.experiments", "selectWorld.experiments", () -> {
               this.menu.play(Sound.OPEN);
               this.original.openExperimentsScreen(this.world.getSettings().dataConfiguration());
            }), Make.link("uranium.create.vanilla", "selectWorld.create", () -> this.open(Swap.original(this.original)))
         )
      );
   }

   private void rules() {
      this.open(new EditGameRulesScreen(this.world.getGameRules().copy(), changed -> {
         this.minecraft.setScreen(this);
         changed.ifPresent(this.world::setGameRules);
      }));
   }
}
