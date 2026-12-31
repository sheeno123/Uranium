package dev.uranium.client.menu.page.loading;

import dev.uranium.client.distant.DistantLand;
import dev.uranium.client.menu.data.LastFrame;
import dev.uranium.client.menu.data.ServerStep;
import dev.uranium.client.menu.data.WorldStep;
import dev.uranium.client.menu.page.Page;
import dev.uranium.client.menu.page.Words;
import dev.uranium.client.menu.page.Wrapped;
import dev.uranium.client.menu.page.dialogs.MessagePage;
import dev.uranium.client.menu.page.pause.PausePage;
import java.util.Arrays;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.ProgressScreen;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.progress.StoringChunkProgressListener;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import javax.annotation.Nullable;

/** Has to be a ReceivingLevelScreen, since the game tells only those that the chunks have arrived. */
public final class LoadingScreen extends ReceivingLevelScreen implements Wrapped, LoadingPage.Source {
   private static final double SERVER_SHARE = 0.9;
   private static final double WAITING_FOR_CHUNK = 0.95;
   private static final int RADIUS = 3;
   private final @Nullable StoringChunkProgressListener chunkProgress;
   private final boolean joinsServer;
   private final boolean receives;
   private final LoadingPage page;
   private final int[] chunks = new int[WorldStep.Chunk.values().length];
   private boolean canceled;

   private LoadingScreen(@Nullable StoringChunkProgressListener chunkProgress, boolean receives, Screen original, @Nullable Screen before) {
      super(original instanceof ReceivingLevelScreen level ? level.levelReceived : () -> false, original instanceof ReceivingLevelScreen level ? level.reason : Reason.OTHER);
      this.minecraft = Minecraft.getInstance();
      this.chunkProgress = chunkProgress;
      this.receives = receives;
      LoadingScreen earlier = before instanceof LoadingScreen screen ? screen : null;
      LoadingPage page = Page.in(before) instanceof LoadingPage loading ? loading : null;
      this.joinsServer = page != null && earlier == null || earlier != null && earlier.joinsServer;
      this.canceled = earlier != null && earlier.canceled;
      boolean goesOn = page != null || Page.in(before) instanceof MessagePage message && message.isLoading();
      this.page = new LoadingPage(this, !this.joinsServer, goesOn, () -> this.canceled = true, () -> original);
      if (page != null) {
         this.page.continueFrom(page.fraction());
      }
   }

   /** The game shows up to four screens one after the other. They become one page here. */
   public static @Nullable Screen instead(Screen original, @Nullable Screen before) {
      if (original instanceof ConnectScreen connect) {
         return Connecting.page(connect);
      } else if (original instanceof LevelLoadingScreen level) {
         return new LoadingScreen(level.progressListener, false, original, before);
      } else if (!(Page.in(before) instanceof LoadingPage)) {
         return null;
      } else if (original instanceof ProgressScreen) {
         return before;
      } else {
         return new LoadingScreen(null, true, original, before);
      }
   }

   @Override
   public Page page() {
      return this.page;
   }

   @Override
   public String name() {
      IntegratedServer world = this.minecraft.getSingleplayerServer();
      if (world != null) {
         return world.getWorldData().getLevelName();
      }

      ServerData server = this.minecraft.getCurrentServer();
      return Destination.name().isEmpty() && server != null ? server.name : Destination.name();
   }

   @Override
   public double fraction() {
      if (this.joinsServer) {
         return ServerStep.ALMOST_THERE.fraction();
      } else {
         return this.chunkProgress == null ? WAITING_FOR_CHUNK + (DistantLand.isComing() ? 0.04 * DistantLand.share() : 0.0) : Math.min(100, this.chunkProgress.getProgress()) / 100.0 * SERVER_SHARE;
      }
   }

   @Override
   public String status() {
      if (this.canceled) {
         return Words.of("uranium.loading.canceling", "gui.cancel");
      } else if (this.receives && DistantLand.isComing()) {
         return Component.translatable("uranium.loading.distant", (int)(100.0 * DistantLand.share())).getString();
      } else {
         return this.joinsServer ? LoadingPage.wordsFor(ServerStep.ALMOST_THERE) : Words.of(this.worldStep().key(), "multiplayer.downloadingTerrain");
      }
   }

   private WorldStep worldStep() {
      if (this.chunkProgress == null) {
         return WorldStep.ALMOST_THERE;
      }

      Arrays.fill(this.chunks, 0);
      int middle = this.chunkProgress.getDiameter() / 2;

      for (int x = -RADIUS; x <= RADIUS; x++) {
         for (int z = -RADIUS; z <= RADIUS; z++) {
            this.chunks[stateOf(this.chunkProgress.getStatus(middle + x, middle + z)).ordinal()]++;
         }
      }

      IntegratedServer world = this.minecraft.getSingleplayerServer();
      return WorldStep.of(this.chunks, world != null && world.getWorldData().overworldData().getGameTime() == 0L);
   }

   private static WorldStep.Chunk stateOf(@Nullable ChunkStatus status) {
      if (status == null || !status.isOrAfter(ChunkStatus.NOISE)) {
         return WorldStep.Chunk.NOTHING;
      } else if (!status.isOrAfter(ChunkStatus.FEATURES)) {
         return WorldStep.Chunk.TERRAIN;
      } else if (!status.isOrAfter(ChunkStatus.LIGHT)) {
         return WorldStep.Chunk.TREES;
      } else {
         return status.isOrAfter(ChunkStatus.FULL) ? WorldStep.Chunk.FINISHED : WorldStep.Chunk.LIGHT;
      }
   }

   @Override
   public void tick() {
      if (this.canceled) {
         if (this.minecraft.level != null) {
            this.leave();
         }
      } else if (this.receives) {
         super.tick();
      }
   }

   @Override
   public void everyTick() {
      this.tick();
   }

   private void leave() {
      boolean local = this.minecraft.isLocalServer();
      LastFrame.keepOld();
      PausePage.leaveWorld();
      if (local) {
         this.minecraft.setScreen(new SelectWorldScreen(new TitleScreen()));
      }
   }

   @Override
   public void onClose() {
      Destination.set("");
      super.onClose();
   }

   @Override
   public void added() {
      this.page.added();
   }

   @Override
   public void removed() {
      this.page.removed();
   }

   @Override
   protected void init() {
      this.page.init(this.minecraft, this.width, this.height);
   }

   @Override
   protected void repositionElements() {
      this.page.resize(this.minecraft, this.width, this.height);
   }

   @Override
   public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
      this.page.render(graphics, mouseX, mouseY, partialTick);
   }

   @Override
   public Component getNarrationMessage() {
      return this.page.getNarrationMessage();
   }

   @Override
   public boolean keyPressed(int key, int scancode, int modifiers) {
      return this.page.keyPressed(key, scancode, modifiers);
   }

   @Override
   public boolean keyReleased(int key, int scancode, int modifiers) {
      return this.page.keyReleased(key, scancode, modifiers);
   }

   @Override
   public void mouseMoved(double x, double y) {
      this.page.mouseMoved(x, y);
   }

   @Override
   public boolean mouseClicked(double x, double y, int button) {
      return this.page.mouseClicked(x, y, button);
   }

   @Override
   public boolean mouseReleased(double x, double y, int button) {
      return this.page.mouseReleased(x, y, button);
   }
}