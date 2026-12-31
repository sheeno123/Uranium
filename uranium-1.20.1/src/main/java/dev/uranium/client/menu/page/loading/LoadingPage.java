package dev.uranium.client.menu.page.loading;

import dev.uranium.client.menu.data.Loading;
import dev.uranium.client.menu.data.ServerStep;
import dev.uranium.client.menu.layout.Arrangement;
import dev.uranium.client.menu.layout.Middle;
import dev.uranium.client.menu.page.Page;
import dev.uranium.client.menu.page.Words;
import dev.uranium.client.menu.widget.LoadingView;
import dev.uranium.client.menu.widget.MenuItem;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

public final class LoadingPage extends Page implements LoadingView.Progress {
   private static final double PAUSE = 0.05;
   private static final int SPARKS = 18;
   private final LoadingPage.Source source;
   private final boolean world;
   private final boolean goesOn;
   private final @Nullable Runnable cancel;
   private final Supplier<Screen> original;
   private final Loading loading = new Loading();
   private String name = "";
   private String status = "";
   private double sinceLook = 0.05;
   private boolean celebrated;

   public LoadingPage(LoadingPage.Source source, boolean world, boolean goesOn, @Nullable Runnable cancel, Supplier<Screen> original) {
      super(world ? "uranium.loading.world" : "uranium.loading.server", world ? "multiplayer.downloadingTerrain" : "connect.connecting", null);
      this.source = source;
      this.world = world;
      this.goesOn = goesOn;
      this.cancel = cancel;
      this.original = original;
   }

   void continueFrom(double fraction) {
      this.loading.reach(fraction);
      this.loading.advance(0.0, false);
   }

   @Override
   public void tick() {
      this.source.everyTick();
   }

   @Override
   protected boolean isBeforeWorld() {
      return false;
   }

   @Override
   protected Screen vanilla() {
      return this.original.get();
   }

   @Override
   protected Arrangement content() {
      return new Middle(new LoadingView(this, this.world));
   }

   @Override
   protected List<MenuItem> footer() {
      return this.cancel == null ? List.of() : List.of(new MenuItem("cancel", CommonComponents.GUI_CANCEL.getString(), () -> this.goBack()));
   }

   @Override
   public void added() {
      this.look();
      super.added();
      if (this.goesOn) {
         this.menu.settle();
      }
   }

   @Override
   public void onClose() {
      if (this.cancel != null) {
         this.cancel.run();
         this.look();
      }
   }

   private void look() {
      this.sinceLook = 0.0;
      this.loading.reach(this.source.fraction());
      this.status = this.source.status();
      this.name = this.source.name();
   }

   @Override
   protected void beforeFrame(double seconds) {
      this.sinceLook += seconds;
      if (this.sinceLook >= 0.05) {
         String before = this.name;
         this.look();
         if (!this.name.equals(before)) {
            this.rebuild();
         }
      }

      this.loading.advance(seconds, this.menu.session().hasMotion());
      if (this.loading.isDone() && !this.celebrated) {
         this.celebrated = true;
         this.menu.burst(this.width / 2.0, this.height / 2.0, 18);
      }
   }

   @Override
   public Component getNarrationMessage() {
      return CommonComponents.joinForNarration(this.getTitle(), Component.literal(this.name));
   }

   @Override
   public boolean isPauseScreen() {
      return false;
   }

   @Override
   public String name() {
      return this.name;
   }

   @Override
   public double fraction() {
      return this.loading.shown();
   }

   @Override
   public String status() {
      return this.status;
   }

   @Override
   public boolean isDone() {
      return this.loading.isDone();
   }

   static String wordsFor(ServerStep step) {
      return Words.of(step.key(), step.gameKey());
   }

   public interface Source {
      /** Not named tick: the build gives the game's methods other names, and would sometimes take this for one of them. Joining a server got stuck then. */
      default void everyTick() {
      }

      String name();

      double fraction();

      String status();
   }
}
