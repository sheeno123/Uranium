import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;
import org.objectweb.asm.*;

/** Makes one jar to compile against: the installed game, changed by NeoForge, with everything public that the access transformer names. */
public class Prepare {
   public static void main(String[] args) throws IOException {
      Set<String> open = new HashSet<>(), changeable = new HashSet<>(), left = new TreeSet<>();
      for (String line : Files.readAllLines(Path.of(args[1]))) {
         String[] words = line.split("#")[0].trim().split("\\s+");
         if (words.length > 1) {
            String key = words[1].replace('.', '/') + (words.length > 2 ? " " + words[2] : "");
            open.add(key);
            if (words[0].endsWith("-f")) {
               changeable.add(key);
            }
         }
      }
      left.addAll(open);
      Map<String, byte[]> files = new LinkedHashMap<>();
      for (int i = 2; i < args.length; i++) {
         try (ZipFile zip = new ZipFile(args[i])) {
            for (ZipEntry entry : Collections.list(zip.entries())) {
               if (entry.getName().endsWith(".class")) {
                  files.put(entry.getName(), zip.getInputStream(entry).readAllBytes());
               }
            }
         }
      }
      try (ZipOutputStream out = new ZipOutputStream(new BufferedOutputStream(new FileOutputStream(args[0])))) {
         out.setLevel(1);
         for (Map.Entry<String, byte[]> file : files.entrySet()) {
            ClassWriter writer = new ClassWriter(0);
            new ClassReader(file.getValue()).accept(new ClassVisitor(Opcodes.ASM9, writer) {
               private String name;

               private int access(String key, int access) {
                  left.remove(key);
                  access = changeable.contains(key) ? access & ~Opcodes.ACC_FINAL : access;
                  return open.contains(key) ? access & ~(Opcodes.ACC_PRIVATE | Opcodes.ACC_PROTECTED) | Opcodes.ACC_PUBLIC : access;
               }

               public void visit(int version, int access, String name, String signature, String parent, String[] interfaces) {
                  this.name = name;
                  super.visit(version, this.access(name, access), name, signature, parent, interfaces);
               }

               public void visitInnerClass(String name, String outer, String inner, int access) {
                  super.visitInnerClass(name, outer, inner, open.contains(name) ? this.access(name, access) : access);
               }

               public FieldVisitor visitField(int access, String field, String type, String signature, Object value) {
                  return super.visitField(this.access(this.name + " " + field, access), field, type, signature, value);
               }

               public MethodVisitor visitMethod(int access, String method, String type, String signature, String[] exceptions) {
                  return super.visitMethod(this.access(this.name + " " + method + type, access), method, type, signature, exceptions);
               }
            }, 0);
            out.putNextEntry(new ZipEntry(file.getKey()));
            out.write(writer.toByteArray());
         }
      }
      left.forEach(name -> System.out.println("not found: " + name));
   }
}