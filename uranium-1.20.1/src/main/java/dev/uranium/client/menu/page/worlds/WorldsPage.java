package dev.uranium.client.menu.page.worlds;

import dev.uranium.Uranium;
import dev.uranium.client.menu.data.WorldFiles;
import dev.uranium.client.menu.data.WorldSize;
import dev.uranium.client.menu.layout.Arrangement;
import dev.uranium.client.menu.layout.ListAndDetails;
import dev.uranium.client.menu.page.ConfirmPage;
import dev.uranium.client.menu.page.Make;
import dev.uranium.client.menu.page.Page;
import dev.uranium.client.menu.page.Words;
import dev.uranium.client.menu.page.loading.Destination;
import dev.uranium.client.menu.widget.Fact;
import dev.uranium.client.menu.widget.Link;
import dev.uranium.client.menu.widget.ListEntry;
import dev.uranium.client.menu.widget.MenuItem;
import dev.uranium.client.menu.widget.Sound;
import dev.uranium.client.menu.widget.Widget;
import dev.uranium.client.menu.widget.WorldPicture;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import net.minecraft.client.gui.screens.ErrorScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.storage.LevelStorageException;
import net.minecraft.world.level.storage.LevelSummary;
import org.jetbrains.annotations.Nullable;

public final class WorldsPage extends Page {
   private static final int PATIENCE_MS = 50;
   private static final String ENTRY = "world.";
   private static final String PLAY = "uranium.worlds.play";
   private final SelectWorldScreen original;
   private final WorldPicture picture = new WorldPicture("");
   private WorldFiles files = new WorldFiles();
   private int seenChanges;
   private @Nullable CompletableFuture<List<LevelSummary>> reading;
   private @Nullable List<World> worlds;
   private @Nullable World chosen;

   public WorldsPage(SelectWorldScreen original) {
      super("uranium.worlds", "menu.singleplayer", original.lastScreen);
      this.original = original;
   }

   @Override
   protected Screen vanilla() {
      return this.original;
   }

   @Override
   public void added() {
      Destination.set("");
      this.files = new WorldFiles();
      this.seenChanges = 0;

      try {
         this.reading = Worlds.read();
      } catch (LevelStorageException e) {
         Uranium.LOGGER.error("Could not read the list of worlds", e);
         this.worlds = List.of();
         this.minecraft
            .tell(() -> this.minecraft.setScreen(new ErrorScreen(Component.translatable("selectWorld.unable_to_load"), e.getMessageComponent())));
      }

      this.takeOver(50);
      super.added();
   }

   @Override
   public void removed() {
      super.removed();
      this.files.close();
   }

   private boolean takeOver(int patience) {
      if (this.reading == null) {
         return false;
      }

      List<LevelSummary> read;
      try {
         read = this.reading.get(patience, TimeUnit.MILLISECONDS);
      } catch (TimeoutException e) {
         return false;
      } catch (ExecutionException | InterruptedException e) {
         throw new IllegalStateException("The list of worlds could not be read", e);
      }

      this.reading = null;
      this.worlds = read.stream().map(world -> World.of(world, this.files)).toList();
      this.files.readAll(read.stream().map(Worlds::placeOf).toList());
      String before = this.chosen == null ? "" : this.chosen.id();
      World same = this.worlds.stream().filter(world -> world.id().equals(before)).findFirst().orElse(null);
      this.choose(same == null && !this.worlds.isEmpty() ? this.worlds.get(0) : same);
      return true;
   }

   @Override
   protected void beforeFrame(double seconds) {
      if (this.takeOver(0)) {
         this.rebuild();
         this.menu.open();
      }

      if (this.seenChanges != this.files.changes()) {
         this.seenChanges = this.files.changes();
         this.rebuild();
      }
   }

   private void choose(@Nullable World world) {
      this.chosen = world;
      if (world != null) {
         this.files.choose(Worlds.placeOf(world.summary()));
      }
   }

   @Override
   protected Arrangement content() {
      List<Widget> below = List.of(Make.plus("uranium.worlds.create", "selectWorld.create", this::create));
      if (this.worlds != null && !this.worlds.isEmpty()) {
         List<Widget> list = new ArrayList<>();

         for (World world : this.worlds) {
            ListEntry entry = new ListEntry("world." + world.id(), world, () -> world == this.chosen, () -> {
               this.choose(world);
               this.rebuild();
               this.picture.flash();
            }, this::play);
            list.add(entry.withTip(world.tip()));
         }

         return new ListAndDetails(list, below, this.chosen == null ? List.of() : this.details(this.chosen));
      } else {
         String sentence = this.worlds == null ? I18n.get("selectWorld.loading_list") : Words.of("uranium.worlds.none", "mco.upload.select.world.none");
         return new ListAndDetails(List.of(new Fact(sentence, "")), below, List.of());
      }
   }

   private List<Widget> details(World world) {
      this.picture.show(this.files.large(world.id()));
      List<Widget> details = new ArrayList<>(List.of(this.picture));
      if (world.isReadable()) {
         details.add(new Fact(Words.of("uranium.worlds.mode", "selectWorld.gameMode"), world.mode()));
         details.add(new Fact(Words.of("uranium.worlds.difficulty", "options.difficulty"), world.difficulty()));
         if (!world.otherVersion().isEmpty()) {
            details.add(new Fact(Words.beforeColon(I18n.get("selectWorld.version")), world.otherVersion()));
         }
      }

      if (!world.lastPlayed().isEmpty()) {
         details.add(new Fact(Words.ours("uranium.worlds.last_played"), world.lastPlayed()));
      }

      Long size = this.files.size(world.id());
      details.add(
         new Fact(
            Words.areOurs() ? Words.ours("uranium.worlds.size") : Words.beforeColon(I18n.get("selectWorld.edit.backupSize", "")),
            size == null ? "..." : WorldSize.text(size, Words.locale())
         )
      );
      details.add(Make.link("uranium.worlds.play", "selectWorld.select", this::play));
      details.add(Make.link("uranium.worlds.edit", "selectWorld.edit", this::edit));
      details.add(Make.link("uranium.worlds.delete", "selectWorld.delete", this::askToDelete));
      return details;
   }

   @Override
   protected List<MenuItem> footer() {
      return List.of(new MenuItem("back", CommonComponents.GUI_BACK.getString(), () -> this.goBack()));
   }

   private boolean refuses(boolean possible, String why) {
      if (Worlds.isInUse(this.chosen.id())) {
         this.menu.refuse(I18n.get("selectWorld.locked"));
         return true;
      } else if (!possible) {
         this.menu.refuse(why);
         return true;
      } else {
         return false;
      }
   }

   private void play() {
      if (!this.refuses(!this.chosen.summary().isDisabled(), this.chosen.tip())) {
         this.menu.play(Sound.OPEN);
         Destination.set(this.chosen.name());
         Worlds.play(this.chosen.summary(), this.original);
      }
   }

   private void create() {
      this.menu.play(Sound.OPEN);
      CreateWorldScreen.openFresh(this.minecraft, this.original);
   }

   private void edit() {
      if (!this.refuses(!this.chosen.summary().isDisabled(), this.chosen.tip())) {
         this.menu.play(Sound.OPEN);
         Worlds.edit(this.chosen.summary(), this.original);
      }
   }

   private void askToDelete() {
      if (!this.refuses(true, "")) {
         World world = this.chosen;
         this.open(
            new ConfirmPage(
               new ConfirmPage.Question(
                  "uranium.worlds.delete.title",
                  "selectWorld.delete",
                  world.name(),
                  Words.areOurs() ? Words.ours("uranium.worlds.delete.sentence") : I18n.get("selectWorld.deleteWarning", world.name()),
                  Words.of("uranium.worlds.delete", "selectWorld.deleteButton")
               ),
               this,
               () -> {
                  Worlds.delete(world.id());
                  this.chosen = this.after(world);
                  this.minecraft.setScreen(this);
               }
            )
         );
      }
   }

   private @Nullable World after(World world) {
      int index = this.worlds.indexOf(world);
      return this.worlds.size() < 2 ? null : this.worlds.get(index + 1 < this.worlds.size() ? index + 1 : index - 1);
   }
}
