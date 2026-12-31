package dev.uranium.client.menu.page.skin;

import dev.uranium.Uranium;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.util.tinyfd.TinyFileDialogs;

/** Asks the system for a file on a thread of its own, since the window blocks the one that opens it. */
final class FileWindow {
   private static boolean open;

   private FileWindow() {
   }

   static void choosePicture(Consumer<Path> chosen) {
      if (!open) {
         open = true;
         Thread thread = new Thread(() -> {
            String file = ask();
            Minecraft.getInstance().execute(() -> finish(file, chosen));
         }, "Uranium file window");
         thread.setDaemon(true);
         thread.start();
      }
   }

   private static String ask() {
      try (MemoryStack stack = MemoryStack.stackPush()) {
         PointerBuffer patterns = stack.pointers(stack.UTF8("*.png"));
         return TinyFileDialogs.tinyfd_openFileDialog(null, null, patterns, "PNG", false);
      }
   }

   private static void finish(String file, Consumer<Path> chosen) {
      open = false;
      if (file != null) {
         try {
            chosen.accept(Path.of(file));
         } catch (InvalidPathException e) {
            Uranium.LOGGER.warn("Not the name of a file: {}", file, e);
         }
      }
   }
}