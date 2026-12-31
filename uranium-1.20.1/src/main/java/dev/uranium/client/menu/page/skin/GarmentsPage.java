package dev.uranium.client.menu.page.skin;

import dev.uranium.Uranium;
import dev.uranium.client.menu.data.Closet;
import dev.uranium.client.menu.data.Mojang;
import dev.uranium.client.menu.data.Outfit;
import dev.uranium.client.menu.page.ConfirmPage;
import dev.uranium.client.menu.page.Page;
import dev.uranium.client.menu.page.Words;
import dev.uranium.client.menu.widget.Heading;
import dev.uranium.client.menu.widget.MenuItem;
import dev.uranium.client.menu.widget.Sound;
import dev.uranium.client.menu.widget.WardrobeEntry;
import dev.uranium.client.menu.widget.Widget;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.function.Consumer;
import net.minecraft.client.gui.screens.Screen;
import dev.uranium.client.menu.page.KeyEvent;
import org.jetbrains.annotations.Nullable;

abstract class GarmentsPage extends TurntablePage {
   private final Rack rack;
   private List<String> imported = List.of();
   private final Map<String, GarmentsPage.Entry> entries = new HashMap<>();
   private boolean isListed;
   private int seen = Wardrobe.REAL.version();
   private int seenProfiles = Wardrobe.REAL.profiles();
   private @Nullable String start = "";

   GarmentsPage(String title, Rack rack, @Nullable Screen parent) {
      super(title, title, parent);
      this.rack = rack;
   }

   protected abstract boolean isWorn(Outfit.Piece var1);

   protected abstract void wear(Outfit.Piece var1);

   protected abstract String wrongShape();

   protected abstract String removeQuestion();

   protected final void addImported(List<Widget> rows) {
      if (!this.imported.isEmpty()) {
         rows.add(new Heading(Words.ours("uranium.skin.imported")));

         for (String name : this.imported) {
            Garment garment = this.rack.get(name);
            String from = garment != null && !garment.player().isEmpty()
               ? Words.ours("uranium.skin.copied.from", garment.player())
               : Words.ours("uranium.skin.imported.from");
            rows.add(this.entry(new GarmentsPage.Entry(Outfit.Piece.imported(name), garment), name, from).withTip(Words.ours("uranium.skin.imported.tip")));
         }
      }
   }

   protected final WardrobeEntry entry(GarmentsPage.Entry entry, String name, String description) {
      String id = id(entry.piece);
      this.entries.put(id, entry);
      this.isListed = true;
      return new WardrobeEntry(
         id, name, description, entry.garment == null ? null : entry.garment.icon(), () -> this.isWorn(entry.piece), () -> this.wear(entry.piece)
      );
   }

   private static String id(Outfit.Piece piece) {
      return piece.source().name() + "." + piece.name();
   }

   protected final @Nullable GarmentsPage.Entry focused() {
      return this.menu.focused() instanceof WardrobeEntry focused ? this.entries.get(focused.id()) : null;
   }

   @Override
   public void added() {
      super.added();
      this.lookForFiles();
   }

   @Override
   protected void beforeFrame(double seconds) {
      if (Wardrobe.REAL.version() != this.seen) {
         this.seen = Wardrobe.REAL.version();
         this.rebuild();
      }

      if (Wardrobe.REAL.profiles() != this.seenProfiles) {
         this.seenProfiles = Wardrobe.REAL.profiles();
         this.account = new AccountLook();
      }

      if (this.isListed) {
         this.isListed = false;
         this.startOnWorn();
      }

      super.beforeFrame(seconds);
   }

   private void startOnWorn() {
      Widget focused = this.menu.focused();
      if (this.start != null && (this.start.isEmpty() || focused != null && focused.id().equals(this.start))) {
         for (Map.Entry<String, GarmentsPage.Entry> entry : this.entries.entrySet()) {
            if (this.isWorn(entry.getValue().piece)) {
               this.menu.focusQuietly(entry.getKey());
               this.start = this.menu.focused() == null ? "" : this.menu.focused().id();
            }
         }
      } else {
         this.start = null;
      }
   }

   private void lookForFiles() {
      this.rack.names().thenAcceptAsync(names -> {
         if (!names.equals(this.imported)) {
            this.imported = (List<String>)names;
            if (this.isOpen()) {
               this.rebuild();
            }
         }
      }, this.minecraft);
   }

   private boolean isOpen() {
      return Page.in(this.minecraft.screen) == this;
   }

   protected final void chooseFile() {
      this.menu.play(Sound.PRESS);
      FileWindow.choosePicture(this::importPicture);
   }

   @Override
   public void onFilesDrop(List<Path> files) {
      if (!files.isEmpty()) {
         this.importPicture(files.get(0));
      }
   }

   private void importPicture(Path picture) {
      this.bring(this.rack.add(picture));
   }

   protected final void bring(CompletableFuture<String> arriving) {
      arriving.whenCompleteAsync(
         (name, problem) -> {
            if (problem == null) {
               this.wear(Outfit.Piece.imported(name));
               if (this.isOpen()) {
                  this.menu.clearNotice();
                  this.menu.play(Sound.WEAR);
                  this.showNew(name);
               }
            } else {
               Throwable cause = problem instanceof CompletionException && problem.getCause() != null ? problem.getCause() : problem;
               Uranium.LOGGER.info("The picture was not imported: {}", cause.toString());
               if (this.isOpen()) {
                  this.menu
                     .refuse(
                        cause instanceof Mojang.ProblemException asked
                           ? trouble(asked.problem())
                           : (cause instanceof Closet.WrongShapeException ? this.wrongShape() : Words.ours("uranium.skin.unreadable"))
                     );
               }
            }
         },
         this.minecraft
      );
   }

   static String trouble(Mojang.Problem problem) {
      return Words.ours(switch (problem) {
         case NOBODY -> "uranium.mojang.nobody";
         case NO_SKIN -> "uranium.mojang.no_skin";
         case OFFLINE -> "uranium.mojang.offline";
         case TOO_MANY -> "uranium.mojang.too_many";
         case SIGNED_OUT -> "uranium.mojang.signed_out";
         case REFUSED -> "uranium.mojang.refused";
         case BROKEN -> "uranium.mojang.broken";
      });
   }

   private static String trouble(Throwable problem) {
      return trouble(problem instanceof Mojang.ProblemException asked ? asked.problem() : Mojang.Problem.BROKEN);
   }

   protected abstract @Nullable GarmentsPage.Use use();

   protected boolean isOnlyForYou() {
      return false;
   }

   @Override
   protected List<MenuItem> footer() {
      List<MenuItem> footer = new ArrayList<>();
      if (RealAccount.isUsable()) {
         footer.add(new MenuItem("use", Words.ours("uranium.account.use"), this::askToUse).usableWhen(() -> !this.isOnlyForYou()).orExplain(this::askToUse));
      }

      footer.addAll(super.footer());
      return footer;
   }

   private void askToUse() {
      if (Wardrobe.REAL.isSending()) {
         this.menu.refuse(Words.ours("uranium.account.sending"));
      } else {
         GarmentsPage.Use use = this.use();
         if (use != null) {
            ConfirmPage.Question question = new ConfirmPage.Question(
               "uranium.account.use", "uranium.account.use", use.name, use.sentence, Words.ours("uranium.account.yes")
            );
            this.open(new ConfirmPage(question, this, () -> {
               this.minecraft.setScreen(this);
               this.menu.notice(Words.ours("uranium.account.sending"));
               use.send.accept(this::used);
            }));
         }
      }
   }

   private void used(@Nullable Throwable problem) {
      if (this.isOpen()) {
         if (problem == null) {
            this.menu.notice(Words.ours(this.minecraft.level == null ? "uranium.account.done" : "uranium.account.done.rejoin"));
            this.menu.play(Sound.WEAR);
         } else {
            this.menu.refuse(trouble(problem));
         }
      }
   }

   protected final @Nullable GarmentsPage.Use refuse(String key) {
      this.menu.refuse(Words.ours(key));
      return null;
   }

   protected final @Nullable GarmentsPage.Use refuse(Throwable problem) {
      this.menu.refuse(trouble(problem));
      return null;
   }

   private void showNew(String name) {
      List<String> names = new ArrayList<>(this.imported);
      if (!names.contains(name)) {
         names.add(name);
      }

      names.sort(String.CASE_INSENSITIVE_ORDER);
      this.imported = List.copyOf(names);
      boolean isTryingOn = this.focused() != null;
      this.rebuild();
      if (isTryingOn) {
         this.menu.focusQuietly(id(Outfit.Piece.imported(name)));
      }
   }

   @Override
   protected boolean otherKey(KeyEvent event) {
      GarmentsPage.Entry focused = this.focused();
      if (focused == null || focused.piece.source() != Outfit.Source.IMPORTED || event.input() != 76 && event.input() != 42) {
         return false;
      }

      String name = focused.piece.name();
      ConfirmPage.Question question = new ConfirmPage.Question(
         this.removeQuestion(),
         "selectServer.delete",
         name,
         Words.ours("uranium.skin.remove.sentence"),
         Words.of("uranium.skin.remove.yes", "selectServer.deleteButton")
      );
      this.open(new ConfirmPage(question, this, () -> {
         this.remove(focused.piece);
         this.minecraft.setScreen(this);
      }));
      return true;
   }

   private void remove(Outfit.Piece piece) {
      try {
         this.rack.remove(piece.name());
         this.imported = this.imported.stream().filter(name -> !name.equals(piece.name())).toList();
         if (this.isWorn(piece)) {
            this.wear(Outfit.Piece.ACCOUNT);
         }
      } catch (IOException e) {
         Uranium.LOGGER.warn("Could not remove {}", piece.name(), e);
      }
   }

   protected record Entry(Outfit.Piece piece, @Nullable Garment garment) {
   }

   protected record Use(String name, String sentence, Consumer<Consumer<@Nullable Throwable>> send) {
   }
}
