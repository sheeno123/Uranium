package dev.uranium.client.menu.page.worlds;

import dev.uranium.client.menu.layout.Arrangement;
import dev.uranium.client.menu.layout.Rows;
import dev.uranium.client.menu.page.Buttons;
import dev.uranium.client.menu.page.Make;
import dev.uranium.client.menu.page.Page;
import dev.uranium.client.menu.page.Words;
import dev.uranium.client.menu.page.loading.Destination;
import dev.uranium.client.menu.widget.MenuItem;
import dev.uranium.client.menu.widget.Sound;
import dev.uranium.client.menu.widget.TextField;
import dev.uranium.client.menu.widget.Widget;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState.SelectedGameMode;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState.WorldTypeEntry;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.world.Difficulty;

public final class CreatePage extends Page {
   private static final int LONGEST_TEXT = 32;
   private static final int FULL_NAME = 24;
   private static final int FULL_SEED = 20;
   private static final List<SelectedGameMode> MODES = List.of(SelectedGameMode.SURVIVAL, SelectedGameMode.CREATIVE, SelectedGameMode.HARDCORE);
   private final CreateWorldScreen original;
   private final WorldCreationUiState world;

   public CreatePage(CreateWorldScreen original) {
      super("uranium.create", "selectWorld.create", null);
      this.original = original;
      Buttons.of(original);
      this.world = original.getUiState();
   }

   @Override
   protected Screen vanilla() {
      return this.original;
   }

   @Override
   protected Arrangement content() {
      List<Widget> rows = new ArrayList<>();
      rows.add(
         new TextField(
               "uranium.create.name",
               Words.of("uranium.create.name", "selectWorld.enterName"),
               this.world.getName(),
               32,
               I18n.get("selectWorld.newWorld"),
               TextField::isVisible,
               this.world::setName
            )
            .fullAt(24)
      );
      rows.add(
         new TextField(
               "uranium.create.seed",
               Words.of("uranium.create.seed", "selectWorld.enterSeed"),
               this.world.getSeed(),
               32,
               Words.areOurs() ? Words.ours("uranium.create.seed.random") : "",
               TextField::isVisible,
               this.world::setSeed
            )
            .fullAt(20)
            .withTip(Words.areOurs() ? "" : I18n.get("selectWorld.seedInfo"))
      );
      rows.add(
         Make.cycle(
               "uranium.create.mode",
               "selectWorld.gameMode",
               () -> MODES,
               this.world::getGameMode,
               this.world::setGameMode,
               mode -> mode.displayName.getString()
            )
            .lockedBecause(this::fixedByDebug)
            .withTip(() -> Words.areOurs() ? Words.ours("uranium.create.mode.tip") : this.world.getGameMode().getInfo().getString())
      );
      rows.add(
         Make.cycle(
               "uranium.create.difficulty",
               "options.difficulty",
               () -> List.of(Difficulty.values()),
               this.world::getDifficulty,
               this.world::setDifficulty,
               difficulty -> difficulty.getDisplayName().getString()
            )
            .lockedBecause(() -> this.world.isHardcore() ? Words.of("uranium.create.mode.tip", "selectWorld.gameMode.hardcore.info") : this.fixedByDebug())
      );
      rows.add(
         Make.cycle("uranium.create.type", "selectWorld.mapType", this::types, this.world::getWorldType, this::setType, CreatePage::nameOf)
            .withTip(() -> this.world.getWorldType().isAmplified() ? I18n.get("generator.minecraft.amplified.info") : "")
      );
      rows.add(
         Make.toggle("uranium.create.commands", "selectWorld.allowCommands", this.world::isAllowCommands, this.world::setAllowCommands)
            .lockedBecause(this::fixedByMode)
      );
      rows.add(
         Make.toggle("uranium.create.structures", "selectWorld.mapFeatures", this.world::isGenerateStructures, this.world::setGenerateStructures)
            .lockedBecause(this::fixedByDebug)
      );
      rows.add(
         Make.toggle("uranium.create.chest", "selectWorld.bonusItems", this.world::isBonusChest, this.world::setBonusChest).lockedBecause(this::fixedByMode)
      );
      if (this.world.getPresetEditor() != null) {
         rows.add(Make.link("uranium.create.customize", "selectWorld.customizeType", this::customize));
      }

      rows.add(Make.link("uranium.create.more", "createWorld.tab.more.title", () -> this.open(new CreateMorePage(this.original, this))));
      return new Rows(rows);
   }

   private String fixedByDebug() {
      return this.world.isDebug() ? Words.ours("uranium.create.fixed_by_debug") : "";
   }

   private String fixedByMode() {
      return this.world.isHardcore() ? Words.ours("uranium.create.fixed_by_hardcore") : this.fixedByDebug();
   }

   private List<WorldTypeEntry> types() {
      return Screen.hasAltDown() ? this.world.getAltPresetList() : this.world.getNormalPresetList();
   }

   private void setType(WorldTypeEntry type) {
      this.world.setWorldType(type);
      this.rebuild();
   }

   private static String nameOf(WorldTypeEntry type) {
      return type.isAmplified() && Words.areOurs() ? Words.ours("uranium.create.type.amplified") : type.describePreset().getString();
   }

   private void customize() {
      this.open(this.world.getPresetEditor().createEditScreen(this.original, this.world.getSettings()));
   }

   @Override
   protected List<MenuItem> footer() {
      return List.of(
         new MenuItem("create", Words.of("uranium.create", "selectWorld.create"), this::create),
         new MenuItem("cancel", CommonComponents.GUI_CANCEL.getString(), () -> this.goBack())
      );
   }

   private void create() {
      if (this.world.getName().isBlank()) {
         this.world.setName(I18n.get("selectWorld.newWorld"));
      }

      this.menu.play(Sound.PRESS);
      Destination.set(this.world.getName().trim());
      this.original.onCreate();
   }

   @Override
   public void added() {
      Destination.set("");
      super.added();
   }

   @Override
   public void onClose() {
      this.original.popScreen();
   }
}
