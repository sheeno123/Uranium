package dev.uranium.client.menu.page.pause;

import dev.uranium.client.menu.layout.Arrangement;
import dev.uranium.client.menu.layout.Rows;
import dev.uranium.client.menu.page.Make;
import dev.uranium.client.menu.page.Page;
import dev.uranium.client.menu.page.Words;
import dev.uranium.client.menu.widget.Cycle;
import dev.uranium.client.menu.widget.Fact;
import dev.uranium.client.menu.widget.Link;
import dev.uranium.client.menu.widget.Widget;
import java.util.List;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.achievement.StatsScreen;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.client.gui.screens.social.SocialInteractionsScreen;
import net.minecraft.client.gui.screens.worldselection.EditGameRulesScreen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundChangeDifficultyPacket;
import net.minecraft.world.Difficulty;
import org.jetbrains.annotations.Nullable;

final class WorldPage extends Page {
   private final PausePage pause;
   private @Nullable Difficulty wanted;

   WorldPage(PausePage pause) {
      super("uranium.pause.world", "menu.game", pause);
      this.pause = pause;
   }

   @Override
   public Component getTitle() {
      return this.minecraft.isLocalServer() ? super.getTitle() : Component.literal(Words.of("uranium.pause.server", "menu.game"));
   }

   @Override
   protected Screen vanilla() {
      return new PauseScreen(true);
   }

   @Override
   protected Arrangement content() {
      return new Rows(
         List.of(
            this.difficulty(),
            this.lan(),
            new Link(
               "uranium.advancements",
               Words.of("uranium.advancements", "gui.advancements"),
               () -> this.open(new AdvancementsScreen(this.minecraft.player.connection.getAdvancements()))
            ),
            new Link(
               "uranium.statistics", Words.of("uranium.statistics", "gui.stats"), () -> this.open(new StatsScreen(this, this.minecraft.player.getStats()))
            ),
            this.gameRules(),
            this.otherPlayers()
         )
      );
   }

   private Cycle difficulty() {
      return (Cycle)new Cycle("uranium.options.difficulty", Words.of("uranium.options.difficulty", "options.difficulty"), new Cycle.Setting() {
         @Override
         public String text() {
            return WorldPage.this.difficultyNow().getDisplayName().getString();
         }

         @Override
         public boolean isOff() {
            return false;
         }

         @Override
         public void step(int direction) {
            WorldPage.this.wanted = Make.next(List.of(Difficulty.values()), WorldPage.this.difficultyNow(), direction);
         }
      }).lockedBecause(this::whyNoDifficulty);
   }

   private boolean isAllowedToChange() {
      return this.minecraft.player != null && this.minecraft.player.hasPermissions(2) || this.minecraft.isLocalServer();
   }

   private String whyNoDifficulty() {
      if (this.minecraft.level == null || this.minecraft.player == null) {
         return "";
      }

      if (this.minecraft.level.getLevelData().isHardcore()) {
         return Words.ours("uranium.world_menu.hardcore");
      }

      if (this.minecraft.level.getLevelData().isDifficultyLocked()) {
         return Words.ours("uranium.world_menu.locked");
      }

      return this.isAllowedToChange() ? "" : Words.ours("uranium.world_menu.operator");
   }

   private Difficulty difficultyNow() {
      return this.wanted != null ? this.wanted : (this.minecraft.level == null ? Difficulty.NORMAL : this.minecraft.level.getDifficulty());
   }

   @Override
   public void removed() {
      super.removed();
      if (this.wanted != null
         && this.minecraft.level != null
         && this.minecraft.player != null
         && this.minecraft.level.getDifficulty() != this.wanted
         && this.whyNoDifficulty().isEmpty()) {
         this.minecraft.player.connection.send(new ServerboundChangeDifficultyPacket(this.wanted));
      }

      this.wanted = null;
   }

   private Widget lan() {
      IntegratedServer server = this.minecraft.getSingleplayerServer();
      if (server == null) {
         String why = Words.ours("uranium.world_menu.sp_only");
         return new Link("uranium.pause.lan", Words.of("uranium.pause.lan", "menu.shareToLan"), () -> this.menu.refuse(why)).withTip(why);
      } else {
         return server.isPublished()
            ? new Fact(Words.of("uranium.pause.lan", "menu.shareToLan"), Words.ours("uranium.world_menu.lan_port", server.getPort()))
            : new Link("uranium.pause.lan", Words.of("uranium.pause.lan", "menu.shareToLan"), () -> this.open(new LanPage(this, this.pause)));
      }
   }

   private Widget gameRules() {
      return new Link("uranium.world_menu.game_rules", Words.of("uranium.world_menu.game_rules", "selectWorld.gameRules"), () -> {
         String why = this.whyNoGameRules();
         IntegratedServer server = this.minecraft.getSingleplayerServer();
         if (!why.isEmpty()) {
            this.menu.refuse(why);
         } else {
            this.open(new EditGameRulesScreen(server.getGameRules().copy(), changed -> {
               changed.ifPresent(rules -> server.execute(() -> server.getGameRules().assignFrom(rules, server)));
               this.minecraft.setScreen(this);
            }));
         }
      }).withTip(this::whyNoGameRules);
   }

   private String whyNoGameRules() {
      IntegratedServer server = this.minecraft.getSingleplayerServer();
      if (server == null) {
         return Words.ours("uranium.world_menu.sp_only");
      }

      return server.isHardcore() ? Words.ours("uranium.world_menu.hardcore") : "";
   }

   private Widget otherPlayers() {
      String why = this.minecraft.isLocalServer() && !this.minecraft.getSingleplayerServer().isPublished() ? Words.ours("uranium.world_menu.no_players") : "";
      return new Link("uranium.pause.reporting", Words.of("uranium.pause.reporting", "menu.playerReporting"), () -> {
         if (why.isEmpty()) {
            this.open(new SocialInteractionsScreen());
         } else {
            this.menu.refuse(why);
         }
      }).withTip(why);
   }
}