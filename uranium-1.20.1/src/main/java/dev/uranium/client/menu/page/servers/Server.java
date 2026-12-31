package dev.uranium.client.menu.page.servers;

import dev.uranium.client.menu.page.Words;
import dev.uranium.client.menu.widget.ListEntry;
import dev.uranium.client.menu.widget.Picture;
import net.minecraft.ChatFormatting;
import net.minecraft.SharedConstants;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.Util;
import org.jetbrains.annotations.Nullable;

final class Server implements ListEntry.Server {
   private static final String CANNOT_CONNECT = "multiplayer.status.cannot_connect";
   private static final double MS_PER_SECOND = 1000.0;
   private static final int LONGEST_ADDRESS = 19;
   private final ServerData data;
   private final long asked = Util.getMillis();
   private long answered = Long.MAX_VALUE;
   private Picture icon;
   private byte @Nullable [] iconBytes;
   private @Nullable State seenState;
   private @Nullable Component seenMessage;
   private @Nullable Component seenVersion;

   Server(ServerData data, Picture noIcon) {
      this.data = data;
      this.icon = noIcon;
   }

   /** 1.20.1 leaves its traces in the entry instead of naming the state. */
   State state() {
      if (!this.data.pinged) {
         return State.INITIAL;
      } else if (this.data.ping == -1L || isAbout(this.data.motd, CANNOT_CONNECT)) {
         return State.UNREACHABLE;
      } else if (this.data.ping < 0L) {
         return State.PINGING;
      } else {
         return this.data.protocol == SharedConstants.getCurrentVersion().getProtocolVersion() ? State.SUCCESSFUL : State.INCOMPATIBLE;
      }
   }

   private static boolean isAbout(@Nullable Component message, String key) {
      return message != null && message.getContents() instanceof TranslatableContents text && text.getKey().equals(key);
   }

   ServerData data() {
      return this.data;
   }

   @Override
   public String name() {
      return this.data.name;
   }

   @Override
   public String detail() {
      if (this.isOffline()) {
         return Words.areOurs() ? Words.ours("uranium.servers.offline") : textOf(this.data.motd);
      } else {
         return this.isWaiting() ? I18n.get("multiplayer.status.pinging") : textOf(this.data.motd);
      }
   }

   private static String textOf(@Nullable Component message) {
      return message == null ? "" : ChatFormatting.stripFormatting(message.getString()).strip().replaceAll("\\s+", " ");
   }

   @Override
   public Picture picture() {
      return this.icon;
   }

   byte @Nullable [] iconBytes() {
      return this.iconBytes;
   }

   void setIcon(Picture icon, byte @Nullable [] madeFrom) {
      this.icon = icon;
      this.iconBytes = madeFrom;
   }

   boolean hasNews() {
      boolean news = this.state() != this.seenState || this.data.motd != this.seenMessage || this.data.version != this.seenVersion;
      this.seenState = this.state();
      this.seenMessage = this.data.motd;
      this.seenVersion = this.data.version;
      if (this.isWaiting()) {
         this.answered = Long.MAX_VALUE;
      } else if (this.answered == Long.MAX_VALUE) {
         this.answered = Util.getMillis();
      }

      return news;
   }

   boolean isOffline() {
      return this.state() == State.UNREACHABLE;
   }

   boolean isOnline() {
      return this.state() == State.SUCCESSFUL || this.isOtherVersion();
   }

   boolean isOtherVersion() {
      return this.state() == State.INCOMPATIBLE;
   }

   @Override
   public boolean isWaiting() {
      return !this.isOnline() && !this.isOffline();
   }

   @Override
   public long ping() {
      return this.isOnline() ? Math.max(1L, this.data.ping) : 0L;
   }

   @Override
   public double sinceAsked() {
      return (Util.getMillis() - this.asked) / 1000.0;
   }

   @Override
   public double sinceAnswer() {
      return Math.max(0.0, (Util.getMillis() - this.answered) / 1000.0);
   }

   static String address(String address, boolean hidden) {
      return hidden ? I18n.get("selectServer.hiddenAddress") : (address.length() > 19 ? address.substring(0, 18) + "..." : address);
   }

   String players() {
      return this.isOnline() && this.data.players != null ? this.data.players.online() + " / " + this.data.players.max() : "-";
   }

   String pingText() {
      return this.isOnline()
         ? I18n.get("multiplayer.status.ping", this.ping())
         : (this.isOffline() ? Words.of("uranium.servers.ping.offline", "multiplayer.status.no_connection") : "...");
   }

   String version() {
      return this.isOnline() ? textOf(this.data.version) : "-";
   }

   String tip() {
      if (this.isOtherVersion()) {
         return I18n.get("multiplayer.status.incompatible");
      } else if (this.isOffline()) {
         return textOf(this.data.motd);
      } else {
         return this.isOnline() ? String.join(", ", this.data.playerList.stream().map(Server::textOf).toList()) : "";
      }
   }

   enum State {
      INITIAL,
      PINGING,
      UNREACHABLE,
      INCOMPATIBLE,
      SUCCESSFUL
   }
}
