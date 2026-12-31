package dev.uranium.thread;

import dev.uranium.Uranium;
import net.minecraft.CrashReport;
import net.minecraft.ReportType;
import net.minecraft.util.MemoryReserve;

public final class Startup {
   private Startup() {
   }

   public static void preloadCrashReport() {
      MemoryReserve.allocate();
      Thread loader = new Thread(() -> {
         try {
            new CrashReport("Don't panic!", new Throwable()).getFriendlyReport(ReportType.CRASH);
         } catch (Throwable t) {
            Uranium.LOGGER.debug("Background crash report preload failed", t);
         }
      }, "Uranium crash preload");
      loader.setDaemon(true);
      loader.setPriority(1);
      loader.start();
   }
}
