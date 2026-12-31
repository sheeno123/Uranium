package dev.uranium.client.menu.page.skin;

import dev.uranium.client.menu.data.Mojang;
import dev.uranium.client.menu.data.OfficialCape;
import dev.uranium.client.menu.data.Outfit;
import dev.uranium.client.menu.page.Make;
import dev.uranium.client.menu.page.Page;
import dev.uranium.client.menu.page.Words;
import dev.uranium.client.menu.widget.Figure;
import dev.uranium.client.menu.widget.Fold;
import dev.uranium.client.menu.widget.Heading;
import dev.uranium.client.menu.widget.Picture;
import dev.uranium.client.menu.widget.WardrobeEntry;
import dev.uranium.client.menu.widget.Widget;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.entity.player.PlayerModelPart;
import org.jetbrains.annotations.Nullable;

final class CapesPage extends GarmentsPage {
   private boolean isOpen = Wardrobe.cape().source() == Outfit.Source.OFFICIAL;
   private boolean hasComplained;

   CapesPage(Screen parent) {
      super("uranium.capes", Wardrobe.CAPES, parent);
   }

   @Override
   protected List<Widget> rows() {
      List<Widget> rows = new ArrayList<>();
      if (this.account.cape() != null) {
         rows.add(new Heading(this.name()));
         rows.add(
            this.cape(
               new GarmentsPage.Entry(Outfit.Piece.ACCOUNT, this.account.cape()), Words.ours("uranium.capes.account"), Words.ours("uranium.capes.account.from")
            )
         );
      }

      List<OfficialCape> owned = this.owned();
      if (!owned.isEmpty() && this.account.cape() == null) {
         rows.add(new Heading(this.name()));
      }

      for (OfficialCape cape : owned) {
         rows.add(this.official(cape, Words.ours("uranium.capes.owned")).withTip(Words.ours("uranium.capes.owned.tip")));
      }

      rows.add(new Heading(Words.ours("uranium.capes.built_in")));
      rows.add(this.entry(new GarmentsPage.Entry(Outfit.Piece.NONE, null), Words.ours("uranium.capes.none"), Words.ours("uranium.capes.none.from")));
      rows.add(
         this.cape(
               new GarmentsPage.Entry(Outfit.Piece.URANIUM, Wardrobe.uraniumCape()),
               Words.ours("uranium.capes.uranium"),
               Words.ours("uranium.capes.uranium.from")
            )
            .withTip(Words.ours("uranium.capes.uranium.tip"))
      );
      List<OfficialCape> others = OfficialCape.ALL.stream().filter(capex -> !owned.contains(capex)).toList();
      rows.add(
         new Fold("uranium.capes.official", Words.ours("uranium.capes.official"), Integer.toString(others.size()), () -> this.isOpen, this::turn)
            .withTip(Words.ours("uranium.capes.official.tip"))
      );
      if (this.isOpen) {
         Wardrobe.OFFICIAL.fetchAll(this::missing);

         for (OfficialCape cape : others) {
            rows.add(this.official(cape, cape.from()).withTip(Words.ours("uranium.capes.official.look")));
         }
      }

      this.addImported(rows);
      rows.add(Make.plus("uranium.capes.import", "uranium.capes.import", this::chooseFile).withTip(Words.ours("uranium.capes.import.tip")));
      return rows;
   }

   private WardrobeEntry official(OfficialCape cape, String description) {
      return this.cape(new GarmentsPage.Entry(Outfit.Piece.official(cape.id()), null), cape.name(), description).withIcon(() -> icon(cape));
   }

   private List<OfficialCape> owned() {
      return Wardrobe.REAL.capes().stream().map(cape -> OfficialCape.of(cape.texture(), cape.name())).distinct().toList();
   }

   @Override
   public void added() {
      super.added();
      Wardrobe.REAL.ask();
   }

   @Override
   protected boolean isOnlyForYou() {
      Outfit.Piece worn = Wardrobe.cape();

      return switch (worn.source()) {
         case URANIUM, IMPORTED -> true;
         case OFFICIAL -> Wardrobe.REAL.known() != null && Wardrobe.REAL.owned(OfficialCape.byId(worn.name())) == null;
         case ACCOUNT, NONE -> false;
      };
   }

   @Override
   protected @Nullable GarmentsPage.Use use() {
      Outfit.Piece worn = Wardrobe.cape();
      if (worn.source() == Outfit.Source.URANIUM || worn.source() == Outfit.Source.IMPORTED) {
         return this.refuse("uranium.account.cape.own");
      } else if (worn.source() == Outfit.Source.ACCOUNT) {
         return this.refuse("uranium.account.cape.same");
      } else {
         Mojang.Account account = Wardrobe.REAL.known();
         if (account == null) {
            Throwable problem = Wardrobe.REAL.problem();
            Wardrobe.REAL.ask();
            return problem == null ? this.refuse("uranium.account.asking") : this.refuse(problem);
         } else if (worn.source() == Outfit.Source.NONE) {
            return account.cape().isEmpty()
               ? this.refuse("uranium.account.cape.same")
               : new GarmentsPage.Use(Words.ours("uranium.capes.none.from"), Words.ours("uranium.account.cape.none.sentence"), Wardrobe.REAL::wearNoCape);
         } else {
            OfficialCape cape = OfficialCape.byId(worn.name());
            Mojang.OwnedCape owned = Wardrobe.REAL.owned(cape);
            if (owned == null) {
               return this.refuse("uranium.account.cape.foreign");
            } else {
               return owned.isWorn()
                  ? this.refuse("uranium.account.cape.same")
                  : new GarmentsPage.Use(cape.name(), Words.ours("uranium.account.cape.sentence"), done -> Wardrobe.REAL.wearCape(owned, done));
            }
         }
      }
   }

   private void turn() {
      this.isOpen = !this.isOpen;
      this.hasComplained = false;
      this.rebuild();
   }

   private void missing(Throwable problem) {
      if (!this.hasComplained && this.isOpen && Page.in(this.minecraft.screen) == this) {
         this.hasComplained = true;
         this.menu
            .refuse(
               problem instanceof Mojang.ProblemException asked && asked.problem() != Mojang.Problem.NOBODY
                  ? trouble(asked.problem())
                  : Words.ours("uranium.mojang.broken")
            );
      }
   }

   private static @Nullable Picture icon(OfficialCape cape) {
      Garment garment = Wardrobe.OFFICIAL.get(cape.id());
      return garment == null ? null : garment.icon();
   }

   private WardrobeEntry cape(GarmentsPage.Entry entry, String name, String description) {
      return this.entry(entry, name, description).orWhile(() -> !this.options.isModelPartEnabled(PlayerModelPart.CAPE));
   }

   @Override
   protected boolean isWorn(Outfit.Piece piece) {
      Outfit.Piece worn = Wardrobe.cape();
      return worn.equals(piece) || piece.source() == Outfit.Source.NONE && worn.source() == Outfit.Source.ACCOUNT && this.account.cape() == null;
   }

   @Override
   protected void wear(Outfit.Piece piece) {
      Wardrobe.wearCape(piece);
      if (piece.source() != Outfit.Source.NONE) {
         this.options.toggleModelPart(PlayerModelPart.CAPE, true);
      }
   }

   @Override
   protected void dress(Figure figure) {
      GarmentsPage.Entry focused = this.focused();
      Garment cape = focused == null
         ? this.cape()
         : (focused.piece().source() == Outfit.Source.OFFICIAL ? Wardrobe.OFFICIAL.get(focused.piece().name()) : focused.garment());
      this.dress(figure, this.skin(), this.isSlim(), cape);
   }

   @Override
   protected boolean showsBack() {
      return true;
   }

   @Override
   protected String wrongShape() {
      return Words.ours("uranium.capes.wrong");
   }

   @Override
   protected String removeQuestion() {
      return "uranium.capes.remove";
   }
}
