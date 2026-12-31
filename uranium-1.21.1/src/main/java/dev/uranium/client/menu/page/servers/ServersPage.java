package dev.uranium.client.menu.page.servers;

import com.mojang.blaze3d.platform.InputConstants;
import dev.uranium.client.menu.draw.MenuFiles;
import dev.uranium.client.menu.layout.Arrangement;
import dev.uranium.client.menu.layout.ListAndDetails;
import dev.uranium.client.menu.page.ConfirmPage;
import dev.uranium.client.menu.page.Make;
import dev.uranium.client.menu.page.Page;
import dev.uranium.client.menu.page.Words;
import dev.uranium.client.menu.page.loading.Destination;
import dev.uranium.client.menu.widget.Fact;
import dev.uranium.client.menu.widget.Heading;
import dev.uranium.client.menu.widget.Link;
import dev.uranium.client.menu.widget.ListEntry;
import dev.uranium.client.menu.widget.MenuItem;
import dev.uranium.client.menu.widget.Picture;
import dev.uranium.client.menu.widget.Sound;
import dev.uranium.client.menu.widget.Widget;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import dev.uranium.client.menu.page.KeyEvent;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerList;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.client.server.LanServer;
import net.minecraft.network.chat.CommonComponents;
import javax.annotation.Nullable;

public final class ServersPage extends Page {
   private static final String SERVER = "server.";
   private static final String LAN = "lan.";
   private static final int REFRESH_KEY = 62;
   private final JoinMultiplayerScreen original;
   private final ServerList list;
   private final Pings pings = new Pings(this::iconChanged);
   private final LanGames lanGames = new LanGames();
   private final Picture lanIcon = MenuFiles.picture("gui/icon/server_default").fill(20, 20);
   private List<Server> servers = List.of();
   private List<LanGames.Game> games = List.of();
   private @Nullable ListEntry.Subject chosen;

   public ServersPage(JoinMultiplayerScreen original) {
      super("uranium.servers", "menu.multiplayer", original.lastScreen);
      this.original = original;
      this.list = new ServerList(this.minecraft);
      this.read();
   }

   @Override
   protected Screen vanilla() {
      return this.original;
   }

   private void read() {
      this.list.load();
      this.watchAll();
      this.chosen = this.servers.isEmpty() ? null : this.servers.get(0);
   }

   private void watchAll() {
      List<Server> now = new ArrayList<>();

      for (int i = 0; i < this.list.size(); i++) {
         ServerData data = this.list.get(i);
         now.add(this.servers.stream().filter(server -> server.data() == data).findFirst().orElseGet(() -> this.pings.watch(data)));
      }

      this.servers = now;
   }

   private void refresh() {
      this.menu.play(Sound.OPEN);
      int before = this.servers.indexOf(this.chosen);
      this.pings.stop();
      this.servers = List.of();
      this.games = List.of();
      this.read();
      if (before > 0 && before < this.servers.size()) {
         this.chosen = this.servers.get(before);
      }

      this.lanGames.listen();
      this.rebuild();
   }

   @Override
   public void added() {
      Destination.set("");
      this.lanGames.listen();
      super.added();
   }

   @Override
   public void removed() {
      super.removed();
      this.lanGames.stop();
      this.pings.stop();

      for (Server server : this.servers) {
         if (server.isWaiting()) {
            server.data().setState(ServerData.State.INITIAL);
         }
      }
   }

   @Override
   public void tick() {
      List<LanServer> found = this.lanGames.takeNew(this.minecraft.getNarrator());
      if (found != null) {
         this.games = found.stream().map(serverx -> new LanGames.Game(serverx, this.lanIcon)).toList();
         if (this.chosen == null && !this.games.isEmpty()) {
            this.chosen = this.games.get(0);
         }

         this.rebuild();
      }

      for (Widget widget : this.menu.widgets()) {
         if (widget instanceof ListEntry entry
            && entry.subject() instanceof Server server
            && widget.bottom() >= this.menu.frame().viewTop()
            && widget.y() <= this.menu.frame().viewBottom()) {
            this.pings.ask(server);
         }
      }

      this.pings.tick();
      boolean news = false;

      for (Server server : this.servers) {
         news |= server.hasNews();
      }

      if (news) {
         this.rebuild();
      }
   }

   private void iconChanged(Server server) {
      if (this.servers.contains(server)) {
         this.list.save();
      }
   }

   @Override
   protected Arrangement content() {
      List<Widget> below = List.of(
         Make.plus("uranium.servers.add", "selectServer.add", this::add),
         Make.plus("uranium.servers.direct", "selectServer.direct", () -> this.open(new DirectPage(this))),
         Make.link("uranium.servers.refresh", "selectServer.refresh", this::refresh)
      );
      List<Widget> entries = new ArrayList<>();

      for (int i = 0; i < this.servers.size(); i++) {
         entries.add(this.entry("server." + i, this.servers.get(i)).withTip(this.servers.get(i)::tip));
      }

      for (LanGames.Game game : this.games) {
         entries.add(this.entry("lan." + game.server().getAddress(), game).withTip(I18n.get("lanServer.title")));
      }

      if (entries.isEmpty()) {
         entries.add(new Fact(Words.ours("uranium.servers.none"), ""));
      }

      return new ListAndDetails(entries, below, this.details());
   }

   private ListEntry entry(String id, ListEntry.Subject subject) {
      return new ListEntry(id, subject, () -> subject == this.chosen, () -> {
         this.chosen = subject;
         this.rebuild();
      }, this::join);
   }

   private List<Widget> details() {
      boolean hidden = this.minecraft.options.hideServerAddress;
      if (this.chosen instanceof LanGames.Game game) {
         return List.of(
            new Heading(game.name()),
            new Fact(Words.of("uranium.servers.address", "manageServer.enterIp"), Server.address(game.server().getAddress(), hidden)),
            this.joinLink()
         );
      } else {
         return this.chosen instanceof Server server
            ? List.of(
               new Heading(server.name()),
               new Fact(Words.of("uranium.servers.address", "manageServer.enterIp"), Server.address(server.data().ip, hidden)),
               new Fact(Words.ours("uranium.servers.players"), server.players()),
               new Fact(Words.ours("uranium.servers.ping"), server.pingText()),
               new Fact(Words.beforeColon(Words.of("uranium.servers.version", "selectWorld.version")), server.version()),
               this.joinLink(),
               Make.link("uranium.servers.edit", "selectServer.edit", () -> this.open(ServerPage.edit(this, server.data()))),
               Make.link("uranium.servers.remove", "selectServer.delete", this::askToRemove)
            )
            : List.of();
      }
   }

   private Link joinLink() {
      return Make.link("uranium.servers.join", "selectServer.select", this::join);
   }

   @Override
   protected List<MenuItem> footer() {
      return List.of(new MenuItem("back", CommonComponents.GUI_BACK.getString(), () -> this.goBack()));
   }

   @Override
   protected boolean otherKey(KeyEvent event) {
      if (event.input() == InputConstants.KEY_F5) {
         this.refresh();
         return true;
      } else {
         return false;
      }
   }

   @Override
   protected boolean move(int direction) {
      if (this.menu.focused() instanceof ListEntry entry && entry.subject() instanceof Server server) {
         int from = this.servers.indexOf(server);
         int to = from + direction;
         if (to >= 0 && to < this.servers.size()) {
            this.list.swap(from, to);
            this.watchAll();
            this.rebuild();
            this.menu.moved("server." + to, Sound.CYCLE, 0);
         }

         return true;
      } else {
         return false;
      }
   }

   private void join() {
      if (this.chosen instanceof Server server) {
         this.join(server.data());
      } else if (this.chosen instanceof LanGames.Game game) {
         this.join(new ServerData(game.server().getMotd(), game.server().getAddress(), ServerData.Type.LAN));
      }
   }

   void join(ServerData server) {
      this.menu.play(Sound.OPEN);
      ConnectScreen.startConnecting(this, this.minecraft, ServerAddress.parseString(server.ip), server, false, null);
   }

   void joinDirectly(String address) {
      ServerData known = this.list.get(address);
      if (known == null) {
         known = new ServerData(I18n.get("selectServer.defaultName"), address, ServerData.Type.OTHER);
         this.list.add(known, true);
         this.list.save();
      }

      this.join(known);
   }

   private void add() {
      this.open(ServerPage.add(this));
   }

   void add(ServerData server) {
      ServerData hidden = this.list.unhide(server.ip);
      if (hidden == null) {
         this.list.add(server, false);
      } else {
         hidden.copyNameIconFrom(server);
         hidden.setResourcePackStatus(server.getResourcePackStatus());
      }

      this.list.save();
      this.watchAll();
      this.chosen = this.servers.get(this.servers.size() - 1);
      this.menu.show(this.content(), this.footer());
      this.menu.focusQuietly("server." + (this.servers.size() - 1));
   }

   void change(ServerData server, ServerData changed) {
      server.name = changed.name;
      server.ip = changed.ip;
      server.setResourcePackStatus(changed.getResourcePackStatus());
      server.setState(ServerData.State.INITIAL);
      this.list.save();
      int index = this.servers.indexOf(this.chosen);
      this.servers = this.servers.stream().filter(entry -> entry.data() != server).toList();
      this.watchAll();
      this.chosen = index < 0 ? null : this.servers.get(index);
   }

   private void askToRemove() {
      Server server = (Server)this.chosen;
      String sentence = Words.areOurs() ? Words.ours("uranium.servers.remove.sentence") : I18n.get("selectServer.deleteWarning", server.name());
      this.open(
         new ConfirmPage(
            new ConfirmPage.Question(
               "uranium.servers.remove.title",
               "selectServer.delete",
               server.name(),
               sentence,
               Words.of("uranium.servers.remove.yes", "selectServer.deleteButton")
            ),
            this,
            () -> {
               int index = this.servers.indexOf(server);
               this.list.remove(server.data());
               this.list.save();
               this.watchAll();
               this.chosen = this.servers.isEmpty() ? null : this.servers.get(Math.min(index, this.servers.size() - 1));
               this.minecraft.setScreen(this);
            }
         )
      );
   }
}
