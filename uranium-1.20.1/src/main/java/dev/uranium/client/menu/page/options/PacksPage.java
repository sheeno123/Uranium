package dev.uranium.client.menu.page.options;

import dev.uranium.client.menu.data.PictureFile;
import net.minecraft.Util;
import com.mojang.blaze3d.platform.NativeImage;
import dev.uranium.Uranium;
import dev.uranium.client.menu.layout.Arrangement;
import dev.uranium.client.menu.layout.PackLists;
import dev.uranium.client.menu.page.Page;
import dev.uranium.client.menu.page.Words;
import dev.uranium.client.menu.widget.Heading;
import dev.uranium.client.menu.widget.MenuItem;
import dev.uranium.client.menu.widget.PackEntry;
import dev.uranium.client.menu.widget.Picture;
import dev.uranium.client.menu.widget.Sound;
import dev.uranium.client.menu.widget.Widget;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.packs.PackSelectionModel;
import net.minecraft.client.gui.screens.packs.PackSelectionScreen;
import net.minecraft.client.gui.screens.packs.PackSelectionModel.Entry;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.resources.IoSupplier;
import org.jetbrains.annotations.Nullable;

public final class PacksPage extends Page {
   private static final int ICON = 22;
   private static final int SPARKS = 12;
   private final PackSelectionScreen original;
   private final Map<String, Picture> icons = new HashMap<>();
   private Picture noIcon = new Picture(1, 1, new int[1]);

   public PacksPage(PackSelectionScreen original, @Nullable Screen parent) {
      super("uranium.packs", "resourcePack.title", parent);
      this.original = original;
   }

   @Override
   protected Screen vanilla() {
      return this.original;
   }

   @Override
   protected Arrangement content() {
      PackSelectionModel model = this.original.model;
      return new PackLists(
         this.list(Words.of("uranium.packs.available", "pack.available.title"), model.getUnselected()),
         this.list(Words.of("uranium.packs.active", "pack.selected.title"), model.getSelected())
      );
   }

   private List<Widget> list(String heading, Stream<Entry> packs) {
      List<Widget> list = new ArrayList<>(List.of(new Heading(heading)));
      packs.forEach(
         pack -> {
            PackEntry row = new PackEntry(
               pack.getId(),
               pack.getTitle().getString(),
               pack.getExtendedDescription().getString().replace('\n', ' '),
               this.icon(pack.getId()),
               pack.isSelected(),
               () -> this.toggle(pack)
            );
            if (pack.isSelected() && !pack.isFixedPosition()) {
               row.movedBy(direction -> this.shift(pack, direction));
            }

            if (!pack.getCompatibility().isCompatible()) {
               row.withTip(pack.getCompatibility().getConfirmation().getString());
            }

            list.add(row);
         }
      );
      return list;
   }

   private void toggle(Entry pack) {
      if (pack.isSelected() && !pack.canUnselect()) {
         this.menu.refuse(Words.ours("uranium.packs.always_on"));
      } else {
         boolean on = !pack.isSelected();
         if (on) {
            pack.select();
         } else {
            pack.unselect();
         }

         this.rebuild();
         this.menu.moved(pack.getId(), on ? Sound.ON : Sound.OFF, 12);
      }
   }

   private boolean shift(Entry pack, int direction) {
      if (direction < 0 ? pack.canMoveUp() : pack.canMoveDown()) {
         if (direction < 0) {
            pack.moveUp();
         } else {
            pack.moveDown();
         }

         this.rebuild();
         this.menu.moved(pack.getId(), Sound.CYCLE, 0);
         return true;
      } else {
         return false;
      }
   }

   @Override
   protected boolean move(int direction) {
      boolean var10000;
      if (this.menu.focused() instanceof PackEntry pack && pack.isMovable()) {
         if (!pack.move(direction)) {
         }

         var10000 = true;
      } else {
         var10000 = false;
      }

      return var10000;
   }

   @Override
   protected List<MenuItem> footer() {
      return List.of(new MenuItem("folder", Words.of("uranium.packs.folder", "pack.openFolder"), () -> {
         this.menu.play(Sound.OPEN);
         Util.getPlatform().openUri(this.original.packDir.toUri());
      }), new MenuItem("done", CommonComponents.GUI_DONE.getString(), () -> this.goBack()));
   }

   @Override
   public void onClose() {
      this.original.onClose();
   }

   @Override
   public void tick() {
      boolean reads = this.original.ticksToReload == 1L;
      this.original.tick();
      if (reads) {
         this.icons.clear();
         this.rebuild();
      }
   }

   @Override
   public void onFilesDrop(List<Path> files) {
      this.original.onFilesDrop(files);
   }

   @Override
   public void added() {
      this.original.model.findNewPacks();
      super.added();
   }

   private Picture icon(String id) {
      return this.icons.computeIfAbsent(id, this::readIcon);
   }

   private Picture readIcon(String id) {
      Pack pack = this.minecraft.getResourcePackRepository().getPack(id);
      if (pack != null) {
         try (PackResources files = pack.open()) {
            IoSupplier<InputStream> file = files.getRootResource("pack.png");
            if (file != null) {
               return read(file);
            }
         } catch (Exception e) {
            Uranium.LOGGER.warn("Could not read the icon of the pack {}", id, e);
         }
      }

      return this.defaultIcon();
   }

   private static Picture read(IoSupplier<InputStream> file) throws IOException {
      try (
         InputStream in = file.get();
         NativeImage image = NativeImage.read(in);
      ) {
         return PictureFile.of(image).fill(22, 22);
      }
   }

   private Picture defaultIcon() {
      if (this.noIcon.width() != 22) {
         this.minecraft.getResourceManager().getResource(new ResourceLocation("textures/misc/unknown_pack.png")).ifPresent(resource -> {
            try {
               this.noIcon = read(resource::open);
            } catch (IOException e) {
               Uranium.LOGGER.warn("Could not read the icon for packs without one", e);
            }
         });
      }

      return this.noIcon;
   }
}
