package dev.uranium.client.distant;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.uranium.distant.LandColors;
import dev.uranium.distant.LandLight;
import dev.uranium.distant.LandQuads;
import dev.uranium.distant.LandView;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.ToIntFunction;
import java.util.function.ToLongFunction;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.PointerBuffer;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL31;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

/** Neighboring pieces of land on the graphics card. Every draw costs the processor about the same, however much is in it. */
public final class LandPatch implements AutoCloseable {
   /** VulkanMod shares one list of corners up to 65536, and frees it under everything already made when somebody needs more. */
   public static final int MOST = 65536 / 4;
   /** Four by four tiles. */
   private static final int LEVELS = 2;
   private static final int WATER = 5;
   private static final int DOWN = 6;
   private static final int TRUNK = 1;
   /** Bytes. */
   private static final int QUAD = 32;
   /** So that sides seen together mostly follow each other. */
   private static final int[] ORDER = new int[]{LandQuads.NORTH, LandQuads.WEST, LandQuads.UP, WATER, LandQuads.EAST, LandQuads.SOUTH, DOWN};
   private static final float[] SHADE = new float[]{0.72F, 0.72F, 1.0F, 0.72F, 0.72F, 1.0F, 0.72F};
   final List<LandPiece> pieces;
   final long key;
   final int x;
   final int z;
   final int size;
   final int bottom;
   final int top;
   /** What the game's own shaders and VulkanMod draw. Null with a shader pack. */
   final @Nullable VertexBuffer buffer;
   /** With a shader pack: a buffer with every quad once, which {@link PackLand} makes the corners from. Reading whole corners took longer than drawing them. */
   private int quads;
   private int texture;
   /** Of the quads of every piece, one side after the other. */
   private final int[] starts;
   private boolean hasWater;
   /** Of all its pieces together. */
   int drawn;

   LandPatch(List<LandPiece> pieces, LandPaints paints, boolean forPack) {
      this.pieces = pieces;
      this.key = around(pieces.get(0).key);
      this.size = 32 << LandView.level(this.key);
      this.x = LandView.tileX(this.key) * this.size;
      this.z = LandView.tileZ(this.key) * this.size;
      this.bottom = pieces.stream().mapToInt(piece -> piece.quads.bottom()).min().getAsInt();
      this.top = pieces.stream().mapToInt(piece -> piece.quads.top()).max().getAsInt();
      BufferBuilder builder = forPack ? null : Tesselator.getInstance().getBuilder();
      if (!forPack) {
         builder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR_LIGHTMAP);
      }

      ByteBuffer packed = forPack ? MemoryUtil.memAlloc(pieces.stream().mapToInt(piece -> piece.quads.count()).sum() * QUAD) : null;
      this.starts = new int[ORDER.length * pieces.size() + 1];
      int next = 0;

      for (int kind : ORDER) {
         for (LandPiece piece : pieces) {
            this.starts[next + 1] = this.starts[next];
            next++;

            for (int j = 0; j < piece.quads.count(); j++) {
               long quad = piece.quads.quad(j);
               if (kind(quad) == kind) {
                  this.hasWater |= kind == WATER;
                  write(builder, packed, paints, quad, 1 << LandView.level(piece.key), piece.x - this.x, piece.z - this.z);
                  this.starts[next]++;
               }
            }
         }
      }

      if (forPack) {
         this.buffer = null;
         this.quads = GL15.glGenBuffers();
         GL15.glBindBuffer(GL31.GL_TEXTURE_BUFFER, this.quads);
         GL15.glBufferData(GL31.GL_TEXTURE_BUFFER, packed.flip(), GL15.GL_STATIC_DRAW);
         MemoryUtil.memFree(packed);
         this.texture = GL11.glGenTextures();
         GL11.glBindTexture(GL31.GL_TEXTURE_BUFFER, this.texture);
         GL31.glTexBuffer(GL31.GL_TEXTURE_BUFFER, GL30.GL_RGBA32I, this.quads);
         GL11.glBindTexture(GL31.GL_TEXTURE_BUFFER, 0);
         GL15.glBindBuffer(GL31.GL_TEXTURE_BUFFER, 0);
         return;
      }

      this.buffer = new VertexBuffer(VertexBuffer.Usage.STATIC);
      this.buffer.bind();
      this.buffer.upload(builder.end());
      VertexBuffer.unbind();
   }

   int texture() {
      return this.texture;
   }

   /** Lava is as low as water, but it is solid. */
   private static int kind(long quad) {
      int second = (int)(quad >>> 32);
      int kind = second & 7;
      return kind == WATER && isBright((second < 0 ? 16 : 0) | second >> 11 & 15) ? LandQuads.UP : kind;
   }

   private static boolean isBright(int light) {
      return LandLight.block(light) == 15;
   }

   boolean hasWater() {
      return this.hasWater;
   }

   /** Only the pieces that can be seen, and without the sides that face away from the camera. */
   void draw(Vec3 camera, int which, boolean onlyWater) {
      VertexFormat.IndexType type = RenderSystem.getSequentialBuffer(VertexFormat.Mode.QUADS).type();
      boolean[] seen = new boolean[this.pieces.size()];

      for (int i = 0; i < seen.length; i++) {
         seen[i] = (this.pieces.get(i).drawn & which) != 0;
      }

      try (MemoryStack stack = MemoryStack.stackPush()) {
         IntBuffer counts = stack.mallocInt(this.starts.length);
         PointerBuffer offsets = stack.mallocPointer(this.starts.length);
         int from = 0;

         for (int i = 0; i < this.starts.length; i++) {
            int one = i % seen.length;
            if (i == this.starts.length - 1 || !seen[one] || onlyWater && ORDER[i / seen.length] != WATER || !faces(ORDER[i / seen.length], this.pieces.get(one), camera)) {
               if (this.starts[i] > from) {
                  counts.put((this.starts[i] - from) * 6);
                  offsets.put((long)from * 6 * type.bytes);
               }

               from = this.starts[Math.min(i + 1, this.starts.length - 1)];
            }
         }

         GL14.glMultiDrawElements(GL11.GL_TRIANGLES, counts.flip(), type.asGLType, offsets.flip());
      }
   }

   private static boolean faces(int side, LandPiece piece, Vec3 camera) {
      int size = 32 << LandView.level(piece.key);
      return switch (side) {
         case LandQuads.NORTH -> camera.z < piece.z + size;
         case LandQuads.WEST -> camera.x < piece.x + size;
         case LandQuads.EAST -> camera.x > piece.x;
         case LandQuads.SOUTH -> camera.z > piece.z;
         case DOWN -> camera.y < piece.quads.top();
         default -> camera.y > piece.quads.bottom();
      };
   }

   private static long around(long key) {
      return LandView.key(LandView.level(key) + LEVELS, LandView.tileX(key) >> LEVELS, LandView.tileZ(key) >> LEVELS);
   }

   static List<List<LandPiece>> together(List<LandPiece> pieces) {
      return together(pieces.stream().filter(piece -> piece.quads.count() > 0).toList(), piece -> around(piece.key), piece -> piece.quads.count());
   }

   /** Those from the same place, in the order they came, and never more than fits. */
   public static <T> List<List<T>> together(List<T> all, ToLongFunction<T> place, ToIntFunction<T> count) {
      List<List<T>> groups = new ArrayList<>();
      Map<Long, List<T>> open = new LinkedHashMap<>();
      Map<Long, Integer> counts = new LinkedHashMap<>();

      for (T one : all) {
         long key = place.applyAsLong(one);
         int more = counts.getOrDefault(key, MOST + 1) + count.applyAsInt(one);
         if (more > MOST) {
            more = count.applyAsInt(one);
            open.put(key, new ArrayList<>());
            groups.add(open.get(key));
         }

         open.get(key).add(one);
         counts.put(key, more);
      }

      return groups;
   }

   /** The other way around than {@link LandQuads}. */
   private static void write(@Nullable BufferBuilder to, @Nullable ByteBuffer packed, LandPaints paints, long quad, int step, int atX, int atZ) {
      boolean forPack = packed != null;
      int first = (int)quad;
      int second = (int)(quad >>> 32);
      int kind = second & 7;
      float x0 = atX + (first & 31) * step;
      float z0 = atZ + (first >> 5 & 31) * step;
      int wide = (first >> 10 & 31) + 1;
      int look = first >> 15 & 31;
      float y1 = (first >>> 20) + LandQuads.LOWEST;
      int light = second < 0 ? 16 : 0;
      int painted = second >> 15 & 65535;
      boolean leaves = paints.isLeaves(painted);
      int color = paints.average(painted);
      int paint = (painted & LandColors.PAINTED) == 0 ? 0 : (painted & 32767) + 1;
      // packs have their own idea of where the light comes from. A little darker, because PackLand turns sides a little towards the sky
      float shade = (forPack && !leaves ? SHADE[kind] : 1.0F) * 255.0F / 31.0F;
      if (forPack && leaves) {
         // the shadows that leaves throw on each other
         shade *= 0.88F;
      }

      int red = Math.min(255, Math.round((color >> 10) * shade));
      int green = Math.min(255, Math.round((color >> 5 & 31) * shade));
      int blue = Math.min(255, Math.round((color & 31) * shade));
      float strongest = 228.0F / Math.max(1, Math.max(red, Math.max(green, blue)));
      // where a long edge meets several short ones, rounding could leave single pixels open
      float more = 0.02F * step;
      if (kind == LandQuads.UP || kind == WATER || kind == DOWN) {
         light |= second >> 11 & 15;
         float x1 = x0 + wide * step + more;
         float z1 = z0 + (look + 1) * step + more;
         x0 -= more;
         z0 -= more;
         y1 -= kind == WATER ? 1.0F / 9.0F : 0.0F;
         boolean down = kind == DOWN;
         if (forPack && kind == WATER && !isBright(light)) {
            // packs want the color of the water alone, without the ground below it
            pack(packed, x0, z0, x1, z1, y1, y1, Math.round(red * strongest), Math.round(green * strongest), Math.round(blue * strongest), kind, light, paint, PackLand.WATER);
            return;
         }

         if (forPack) {
            pack(packed, x0, z0, x1, z1, y1, y1, red, green, blue, kind, light, paint, leaves ? PackLand.LEAVES : 0);
            return;
         }

         vertex(to, x0, y1, z0, red, green, blue, kind, light, paint);
         vertex(to, down ? x1 : x0, y1, down ? z0 : z1, red, green, blue, kind, light, paint);
         vertex(to, x1, y1, z1, red, green, blue, kind, light, paint);
         vertex(to, down ? x0 : x1, y1, down ? z1 : z0, red, green, blue, kind, light, paint);
      } else {
         light |= look >> 2 | second >> 10 & 8;
         float y0 = y1 - (second >> 3 & 1023);
         boolean wet = (second & 0x4000) != 0;
         // a little lower than the surface, or single pixels of the wall show through it
         y1 -= wet ? 1.0F / 9.0F + 0.03F : 0.0F;
         boolean alongX = kind == LandQuads.NORTH || kind == LandQuads.SOUTH;
         float from = alongX ? x0 : z0;
         float to1 = from + wide * step;
         float across = (alongX ? z0 : x0) + (kind == LandQuads.SOUTH || kind == LandQuads.EAST ? step : 0);
         if ((look & 3) == TRUNK) {
            // one block wide
            float inwards = 0.5F * (step - 1);
            from += inwards;
            to1 -= inwards;
            across += kind == LandQuads.SOUTH || kind == LandQuads.EAST ? -inwards : inwards;
         } else {
            from -= more;
            to1 += more;
         }

         // seen from outside, every wall starts at its upper left corner
         boolean backwards = kind == LandQuads.NORTH || kind == LandQuads.EAST;
         float left = backwards ? to1 : from;
         float right = backwards ? from : to1;
         float leftX = alongX ? left : across;
         float leftZ = alongX ? across : left;
         float rightX = alongX ? right : across;
         float rightZ = alongX ? across : right;
         if (forPack) {
            pack(packed, leftX, leftZ, rightX, rightZ, y1, y0, red, green, blue, kind, light, paint, wet && !isBright(light) ? PackLand.WET_WALL : leaves ? PackLand.LEAVES : 0);
            return;
         }

         vertex(to, leftX, y1, leftZ, red, green, blue, kind, light, paint);
         vertex(to, leftX, y0, leftZ, red, green, blue, kind, light, paint);
         vertex(to, rightX, y0, rightZ, red, green, blue, kind, light, paint);
         vertex(to, rightX, y1, rightZ, red, green, blue, kind, light, paint);
      }
   }

   /** The other way around than in {@link PackLand}. */
   private static void pack(ByteBuffer to, float x0, float z0, float x1, float z1, float top, float bottom, int red, int green, int blue, int kind, int light, int paint, int tag) {
      to.putFloat(x0).putFloat(z0).putFloat(x1).putFloat(z1).putFloat(top).putFloat(bottom);
      to.putInt(red | green << 8 | blue << 16 | kind << 24 | tag << 27).putInt(LandLight.block(light) | LandLight.sky(light) << 4 | paint << 8);
   }

   /** The shader of this land looks the paint up and has the light in one number. */
   private static void vertex(BufferBuilder to, float x, float y, float z, int red, int green, int blue, int kind, int light, int paint) {
      to.vertex(x, y, z).color(red, green, blue, kind).uv2(paint, LandLight.block(light) | LandLight.sky(light) << 4).endVertex();
   }

   @Override
   public void close() {
      if (this.buffer != null) {
         this.buffer.close();
      } else {
         GL11.glDeleteTextures(this.texture);
         GL15.glDeleteBuffers(this.quads);
      }
   }
}