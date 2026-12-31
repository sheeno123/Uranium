package dev.uranium.client.menu.page.skin;

import dev.uranium.client.menu.data.Outfit;
import dev.uranium.client.menu.layout.Arrangement;
import dev.uranium.client.menu.layout.FigureAndRows;
import dev.uranium.client.menu.page.Page;
import dev.uranium.client.menu.widget.Figure;
import dev.uranium.client.menu.widget.FigureView;
import dev.uranium.client.menu.widget.Widget;
import java.util.List;
import net.minecraft.client.Options;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.SkinCustomizationScreen;
import net.minecraft.world.entity.player.PlayerModelPart;
import org.jetbrains.annotations.Nullable;

abstract class TurntablePage extends Page {
   private static final Figure FIGURE = new Figure();
   private static final PlayerModelPart[] PARTS = PlayerModelPart.values();
   protected final Options options;
   protected AccountLook account;

   TurntablePage(String title, String gameTitle, @Nullable Screen parent) {
      super(title, gameTitle, parent);
      this.options = this.minecraft.options;
      this.account = new AccountLook();
   }

   protected abstract List<Widget> rows();

   protected abstract boolean showsBack();

   protected void dress(Figure figure) {
      this.dress(figure, this.skin(), this.isSlim(), this.visibleCape());
   }

   protected final void dress(Figure figure, @Nullable Garment skin, boolean slim, @Nullable Garment cape) {
      figure.wear(skin == null ? null : skin.picture(), slim, cape == null ? null : cape.picture());
   }

   protected final @Nullable Garment skin() {
      Garment skin = Wardrobe.wornSkin();
      return skin == null ? this.account.skin() : skin;
   }

   protected final boolean isSlim() {
      Boolean wanted = Wardrobe.slim();
      return wanted == null ? this.hasSlimSkin() : wanted;
   }

   protected final boolean hasSlimSkin() {
      Garment skin = Wardrobe.wornSkin();
      return skin == null ? this.account.isSlim() : skin.isSlim();
   }

   protected final @Nullable Garment cape() {
      return Wardrobe.cape().source() == Outfit.Source.ACCOUNT ? this.account.cape() : Wardrobe.wornCape();
   }

   protected final @Nullable Garment visibleCape() {
      return this.options.isModelPartEnabled(PlayerModelPart.CAPE) ? this.cape() : null;
   }

   protected final String name() {
      return this.minecraft.getUser().getName();
   }

   @Override
   protected Screen vanilla() {
      return new SkinCustomizationScreen(this.parent, this.options);
   }

   @Override
   protected Arrangement content() {
      return new FigureAndRows(new FigureView(this.name(), FIGURE), this.rows());
   }

   @Override
   protected void beforeFrame(double seconds) {
      if (this.account.update()) {
         this.rebuild();
      }

      this.dress(FIGURE);

      for (PlayerModelPart part : PARTS) {
         if (part != PlayerModelPart.CAPE) {
            FIGURE.showOuter(outer(part), this.options.isModelPartEnabled(part));
         }
      }

      FIGURE.turn(seconds, this.showsBack(), this.menu.session().time(), this.menu.session().hasMotion());
   }

   private static Figure.Part outer(PlayerModelPart part) {
      return switch (part) {
         case HAT -> Figure.Part.HEAD;
         case JACKET, CAPE -> Figure.Part.BODY;
         case LEFT_SLEEVE -> Figure.Part.LEFT_ARM;
         case RIGHT_SLEEVE -> Figure.Part.RIGHT_ARM;
         case LEFT_PANTS_LEG -> Figure.Part.LEFT_LEG;
         case RIGHT_PANTS_LEG -> Figure.Part.RIGHT_LEG;
      };
   }

   @Override
   public void removed() {
      super.removed();
      FIGURE.letGo();
      this.options.save();
   }
}
