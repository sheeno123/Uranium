package dev.uranium.compat;

import java.io.IOException;
import java.io.Reader;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.TreeSet;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;

public final class Conflicts {
   private static final String MODS = "mods";
   private static final String FILE_HEADER = "# Uranium could not change these classes together with your other mods, so these optimizations are off.\n# They are tried again when you add, remove or update a mod, or when you delete this file.\n";
   private final Path file;
   private final String mods;
   private final Set<String> failed = new TreeSet<>();
   private final Map<String, Set<String>> changed = new ConcurrentHashMap<>();

   public Conflicts(Path file, String mods) {
      this.file = file;
      this.mods = mods;
      if (Files.exists(file)) {
         Properties properties = new Properties();

         try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            properties.load(reader);
         } catch (IOException | IllegalArgumentException e) {
            return;
         }

         if (mods.equals(properties.getProperty("mods"))) {
            this.failed.addAll(properties.stringPropertyNames());
            this.failed.remove("mods");
         }
      }
   }

   public boolean hasFailed(String module) {
      return this.failed.contains(module);
   }

   public void forget(String module) throws IOException {
      Properties left = new Properties();
      this.failed.stream().filter(other -> !other.equals(module)).forEach(other -> left.setProperty(other, "before"));
      this.write(left);
      this.failed.remove(module);
   }

   public void changes(String module, String className) {
      this.changed.computeIfAbsent(className, name -> ConcurrentHashMap.newKeySet()).add(module);
   }

   public void writeDown(ClassLoader game) throws IOException {
      Properties problems = new Properties();

      for (Entry<String, Set<String>> entry : this.changed.entrySet()) {
         if (!loads(entry.getKey(), game)) {
            entry.getValue().forEach(module -> problems.setProperty(module, entry.getKey()));
         }
      }

      if (!problems.isEmpty()) {
         this.failed.forEach(module -> problems.putIfAbsent(module, "before"));
         this.write(problems);
      }
   }

   private void write(Properties problems) throws IOException {
      problems.setProperty("mods", this.mods);
      StringWriter lines = new StringWriter();
      problems.store(lines, null);
      String text = "# Uranium could not change these classes together with your other mods, so these optimizations are off.\n# They are tried again when you add, remove or update a mod, or when you delete this file.\n"
         + String.join("\n", lines.toString().lines().skip(1L).toList())
         + "\n";
      Files.createDirectories(this.file.getParent());
      Files.writeString(this.file, text, StandardCharsets.UTF_8);
   }

   private static boolean loads(String className, ClassLoader game) {
      try {
         Class.forName(className, false, game);
         return true;
      } catch (ClassNotFoundException | LinkageError | RuntimeException e) {
         return false;
      }
   }

   public static String fingerprint(Collection<String> modsAndVersions) {
      List<String> sorted = modsAndVersions.stream().sorted().toList();
      return sorted.size() + "-" + Integer.toHexString(sorted.hashCode());
   }
}
