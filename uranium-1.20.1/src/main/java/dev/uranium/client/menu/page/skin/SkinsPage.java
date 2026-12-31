package dev.uranium.client.menu.page.skin;

import dev.uranium.client.menu.data.Mojang;
import dev.uranium.client.menu.data.Outfit;
import dev.uranium.client.menu.page.Make;
import dev.uranium.client.menu.page.Words;
import dev.uranium.client.menu.widget.Figure;
import dev.uranium.client.menu.widget.Heading;
import dev.uranium.client.menu.widget.TextField;
import dev.uranium.client.menu.widget.Widget;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.gui.screens.Screen;
import org.jetbrains.annotations.Nullable;

final class SkinsPage extends GarmentsPage {
   private static final int LONGEST_NAME = 16;
   private String player = "";
   private boolean copying;

   SkinsPage(Screen parent) {
      super("uranium.skins", Wardrobe.SKINS, parent);
   }

   @Override
   protected List<Widget> rows() {
      List<Widget> rows = new ArrayList<>();
      rows.add(new Heading(this.name()));
      rows.add(this.entry(new GarmentsPage.Entry(Outfit.Piece.ACCOUNT, this.account.skin()), this.name(), Words.ours("uranium.skins.account")));
      this.addImported(rows);
      rows.add(Make.plus("uranium.skins.import", "uranium.skins.import", this::chooseFile).withTip(Words.ours("uranium.skins.import.tip")));
      rows.add(
         new TextField(
               "uranium.skins.player",
               Words.ours("uranium.skins.player"),
               this.player,
               16,
               Words.ours("uranium.skins.player.empty"),
               SkinsPage::isLetter,
               typed -> this.player = typed
            )
            .onEnter(this::copy)
            .withTip(Words.ours("uranium.skins.player.tip"))
      );
      rows.add(Make.plus("uranium.skins.copy", "uranium.skins.copy", this::copy).withTip(Words.ours("uranium.skins.copy.tip")));
      rows.add(
         Make.cycle(
            "uranium.skins.arms",
            "uranium.skins.arms",
            () -> List.of(false, true),
            this::isSlim,
            this::setSlim,
            slim -> Words.ours(slim ? "uranium.skins.arms.slim" : "uranium.skins.arms.classic")
         )
      );
      return rows;
   }

   @Override
   protected @Nullable GarmentsPage.Use use() {
      Outfit.Piece worn = Wardrobe.skin();
      Garment skin = this.skin();
      boolean slim = this.isSlim();
      if (worn.equals(Outfit.Piece.ACCOUNT) && slim == this.account.isSlim()) {
         return this.refuse("uranium.account.skin.same");
      } else {
         return skin == null
            ? this.refuse("uranium.skin.unreadable")
            : new GarmentsPage.Use(Wardrobe.skinName(), Words.ours("uranium.account.skin.sentence"), done -> Wardrobe.REAL.wearSkin(skin, slim, done));
      }
   }

   private static boolean isLetter(int letter) {
      return letter < 128 && Mojang.isName(Character.toString(letter));
   }

   private void copy() {
      String name = this.player;
      if (name.isEmpty()) {
         this.menu.refuse(Words.ours("uranium.skins.copy.nameless"));
      } else if (!this.copying) {
         this.copying = true;
         this.menu.notice(Words.ours("uranium.skins.copy.looking", name));
         Mojang mojang = Wardrobe.mojang();
         CompletableFuture<String> arriving = Wardrobe.SKINS.add(closet -> {
            Mojang.Look look = mojang.lookOf(name);
            return closet.add(look.name(), Garment.copied(mojang.picture(look.skin()), look.name(), look.slim()));
         });
         this.bring(arriving.whenCompleteAsync((added, problem) -> {
            this.copying = false;
            if (problem == null) {
               this.player = "";
            }
         }, this.minecraft));
      }
   }

   private void setSlim(boolean slim) {
      Wardrobe.setSlim(slim == this.hasSlimSkin() ? null : slim);
   }

   @Override
   protected boolean isWorn(Outfit.Piece piece) {
      return Wardrobe.skin().equals(piece);
   }

   @Override
   protected void wear(Outfit.Piece piece) {
      Wardrobe.wearSkin(piece);
   }

   @Override
   protected void dress(Figure figure) {
      GarmentsPage.Entry focused = this.focused();
      if (focused != null && !this.isWorn(focused.piece())) {
         boolean slim = focused.piece().equals(Outfit.Piece.ACCOUNT) ? this.account.isSlim() : focused.garment() != null && focused.garment().isSlim();
         this.dress(figure, focused.garment(), slim, this.visibleCape());
      } else {
         super.dress(figure);
      }
   }

   @Override
   protected boolean showsBack() {
      return false;
   }

   @Override
   protected String wrongShape() {
      return Words.ours("uranium.skins.wrong");
   }

   @Override
   protected String removeQuestion() {
      return "uranium.skins.remove";
   }
}
