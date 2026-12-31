package dev.uranium.client.distant;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.uranium.Uranium;
import dev.uranium.client.ShaderPack;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL31;

/**
 * Land with the light, the fog and everything else of a shader pack. It uses the programs that Oculus makes from the pack for solid blocks
 * and water drawn the way the game does. Embeddium has its own, so hardly anything else uses these, and they get a hole where the real chunks are.
 */
public final class PackLand {
   private static final Pattern MAIN = Pattern.compile("\\bvoid\\s+main\\s*\\(\\s*(void)?\\s*\\)");
   /** The last one there always is, far away from those that Oculus gives to packs. */
   private static final int UNIT = 31;
   private static final String[] NAMES = new String[]{"uranium_Real", "uranium_Atlas", "uranium_Paints", "uranium_Quads"};
   /** Without any data. The shader makes the corners itself. */
   private static int corners;
   private static final Pattern SAMPLE = Pattern.compile("\\btexture\\s*\\(\\s*(tex|texture|gtexture)\\s*,");
   private static final Pattern HEAD = Pattern.compile("\\A(?:\\s*(?:#(?:version|extension)[^\\n]*|//[^\\n]*)?\\n)*");
   /** What a corner has, and where the shader below has the same for land. */
   private static final Map<String, String> INPUTS = Map.of(
      "iris_Position", "vec4(position, 1.0)", "iris_Normal", "vec4(normal, 0.0)", "iris_UV0", "vec4(uv, 0.0, 1.0)", "iris_Color", "color",
      "iris_UV2", "vec4(light, 0.0, 1.0)", "mc_Entity", "vec4(block, -1.0, 0.0, 1.0)", "mc_midTexCoord", "vec4(middle, 0.0, 1.0)", "at_tangent", "tangent"
   );
   /** What {@link LandPatch} tells the shader about a quad. */
   static final int LEAVES = 1;
   static final int WATER = 2;
   static final int WET_WALL = 3;

   /**
    * The same without the hole. Where a shader leaves pixels out, graphics cards also work on those behind others.
    * Every dimension has its own.
    */
   private static final Map<ShaderInstance, ShaderInstance> WHOLE = new WeakHashMap<>();
   private static boolean makingWhole;
   /** Packs that grow grass on solid blocks do it in stages that land cannot go through, but not on blocks with holes in them. */
   private static String program = "terrain_solid";

   private PackLand() {
   }

   /** They are made in this order: solid, then cutout. */
   public static boolean isForLand(String name) {
      if (name.equals("terrain_solid")) {
         program = name;
      }

      return name.startsWith(program);
   }

   public static boolean needsWhole(String name) {
      return name.equals(program) || name.equals("terrain_translucent");
   }

   private static boolean isPrepared(@Nullable ShaderInstance shader) {
      return shader != null && GL20.glGetUniformLocation(shader.getId(), "uranium_Center") >= 0;
   }

   /** Has Oculus do what it has just done once more. */
   @SuppressWarnings("unchecked")
   public static void makeWhole(ShaderInstance usual, Object pipeline, Object... with) {
      makingWhole = true;

      try {
         Object[] all = Stream.concat(Stream.of(pipeline), Stream.of(with)).toArray();

         for (Method method : Class.forName("net.irisshaders.iris.pipeline.programs.ShaderCreator").getMethods()) {
            if (method.getName().equals("create") && method.getParameterCount() == all.length) {
               ShaderInstance whole = (ShaderInstance)method.invoke(null, all);
               WHOLE.put(usual, whole);
               // what Oculus closes together with the pipeline
               Field loaded = pipeline.getClass().getDeclaredField("loadedShaders");
               loaded.setAccessible(true);
               ((Set<ShaderInstance>)loaded.get(pipeline)).add(whole);
            }
         }
      } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
         Uranium.LOGGER.warn("Distant land is a little slower with this shader pack", e);
      } finally {
         makingWhole = false;
      }
   }

   /** Before Oculus compiles it. Without real chunks around it, the reach is 0 and nothing changes for others. */
   public static void leaveHole(Map<Object, String> sources, boolean water) {
      Object vertex = null;
      Object fragment = null;

      for (Map.Entry<Object, String> source : sources.entrySet()) {
         if (source.getValue() != null) {
            switch (source.getKey().toString()) {
               case "VERTEX" -> vertex = source.getKey();
               case "FRAGMENT" -> fragment = source.getKey();
               default -> {
                  // the place would have to go through these stages too
                  program = "terrain_cutout";
                  return;
               }
            }
         }
      }

      String from = sources.get(vertex);
      StringBuilder usual = new StringBuilder();
      StringBuilder land = new StringBuilder();

      for (Map.Entry<String, String> input : INPUTS.entrySet()) {
         String name = input.getKey();
         Matcher declared = Pattern.compile("\\bin\\s+(\\w+)\\s+" + name + "\\s*;").matcher(from);
         if (declared.find()) {
            String type = declared.group(1);
            from = from.replaceAll("\\b" + name + "\\b", "uranium_" + name)
               .replaceAll("\\bin\\s+\\w+\\s+uranium_" + name + "\\s*;", "in " + type + " " + name + ";\n" + type + " uranium_" + name + ";");
            usual.append("uranium_").append(name).append(" = ").append(name).append(";\n");
            land.append("uranium_").append(name).append(" = ").append(type).append("(").append(input.getValue()).append(");\n");
         }
      }

      // samplers of different kinds must not start in the same place, also while others use the program
      from = from.replaceFirst("(#version[^\\n]*\\n)", "$1#extension GL_ARB_shading_language_420pack : enable\n");
      // the crowns of trees catch light like something round, and everything a little from above, or packs leave all sides away from the sun black.
      // packs look at how far it is from the water to what is behind it. This ground covers just as much of the picture, only further away,
      // but not so far that the lower parts of the land show in front of it
      sources.put(vertex, wrap(from, """
         #ifdef GL_ARB_shading_language_420pack
         layout(binding = PLACE)
         #endif
         uniform isamplerBuffer uranium_Quads;
         uniform vec3 uranium_Center;
         uniform vec3 uranium_Place;
         uniform vec3 uranium_Offset;
         uniform vec4 uranium_Surface;
         uniform vec2 uranium_Blocks;
         out vec3 uranium_Section;
         out vec2 uranium_Face;
         flat out int uranium_Paint;
         void uranium_land() {
             ivec4 around = texelFetch(uranium_Quads, gl_VertexID / 4 * 2);
             ivec4 look = texelFetch(uranium_Quads, gl_VertexID / 4 * 2 + 1);
             int corner = gl_VertexID & 3;
             bool second = corner >= 2;
             bool other = corner == 1 || corner == 2;
             int side = look.z >> 24 & 7;
             int kind = look.z >> 27 & 3;
             bool flat_ = side == 2 || side >= 5;
             bool alongX = side == 6 ? other : second;
             bool alongZ = !flat_ || side == 6 ? second : other;
             vec3 position = vec3(intBitsToFloat(alongX ? around.z : around.x), intBitsToFloat(other ? look.y : look.x), intBitsToFloat(alongZ ? around.w : around.y));
             vec3 across = side == 0 ? vec3(0.0, 0.0, -1.0) : side == 4 ? vec3(0.0, 0.0, 1.0) : side == 1 ? vec3(-1.0, 0.0, 0.0) : side == 3 ? vec3(1.0, 0.0, 0.0) : vec3(0.0, side == 6 ? -1.0 : 1.0, 0.0);
             uranium_Face = flat_ ? position.xz : vec2(position.x * across.z - position.z * across.x, -position.y);
             uranium_Paint = kind == 2 ? -1 : (look.w >> 8 & 65535) - 1;
             vec2 uv = kind == 2 ? vec2(second ? uranium_Surface.z : uranium_Surface.x, other ? uranium_Surface.w : uranium_Surface.y) : uranium_Face / BLOCKS;
             vec2 middle = kind == 2 ? (uranium_Surface.xy + uranium_Surface.zw) * 0.5 : uv;
             // less light gets down to the lower end of walls
             vec4 color = vec4(vec3(look.z & 255, look.z >> 8 & 255, look.z >> 16 & 255) / 255.0 * (flat_ || !other ? 1.0 : 0.75) * (kind == 2 ? BED : GRAIN), 1.0);
             vec2 light = vec2(look.w & 15, look.w >> 4 & 15) * 16.0;
             float block = kind == 1 ? uranium_Blocks.x : kind == 2 ? uranium_Blocks.y : -1.0;
             vec4 tangent = vec4(flat_ ? vec3(1.0, 0.0, 0.0) : vec3(across.z, 0.0, -across.x), 1.0);
             vec3 normal = kind == 1 ? normalize(across * 0.5 + vec3(0.0, 1.0, 0.0)) : normalize(across + vec3(0.0, 0.8, 0.0));
             uranium_Section = (position + uranium_Place - across * 0.02) / 16.0;
             position += kind > 1 ? BEHIND * (position + uranium_Offset) : vec3(0.0);
             LAND
         }
         void main() {
             uranium_Section = vec3(0.0);
             uranium_Face = vec2(0.0);
             uranium_Paint = -1;
             USUAL
             if (uranium_Center.z > 0.0) {
                 uranium_land();
             }
             uranium_main();
         }
         """.replace("PLACE", String.valueOf(UNIT - NAMES.length + 1)).replace("BLOCKS", Grain.BLOCKS + ".0").replace("BEHIND", water ? "0.0" : "0.04").replace("BED", water ? "1.0" : "0.3").replace("GRAIN", String.valueOf(1.0F / Grain.BRIGHT)).replace("USUAL", usual).replace("LAND", land)));
      if (makingWhole) {
         // many packs leave pixels out themselves, but never those of land. This way none of the hidden ones are worked on
         String first = water ? sources.get(fragment) : paint(sources.get(fragment));
         sources.put(fragment, first.replaceFirst("(#version[^\\n]*\\n)", "$1#extension GL_ARB_shader_image_load_store : enable\n") + """

            #ifdef GL_ARB_shader_image_load_store
            layout(early_fragment_tests) in;
            #endif
            """);
         return;
      }

      // one bit for each section that the game draws itself, see RealChunks
      sources.put(fragment, wrap(water ? sources.get(fragment) : paint(sources.get(fragment)), """
         uniform sampler2D uranium_Real;
         uniform vec3 uranium_Center;
         in vec3 uranium_Section;
         void main() {
             ivec3 place = ivec3(floor(uranium_Section));
             if (uranium_Center.z > 0.0 && max(abs(place.x), abs(place.z)) <= int(uranium_Center.z)) {
                 vec4 bytes = texelFetch(uranium_Real, ivec2(place.x + int(uranium_Center.x) + 128, place.z + int(uranium_Center.y) + 128) & 127, 0);
                 int bit = clamp(place.y, 0, 31);
                 int part = bit / 8;
                 float value = part == 0 ? bytes.r : part == 1 ? bytes.g : part == 2 ? bytes.b : bytes.a;
                 if (((int(value * 255.0 + 0.5) >> (bit & 7)) & 1) != 0) {
                     discard;
                 }
             }
             uranium_main();
         }
         """.replace("uniform vec3 uranium_Center;\n", water ? "uniform vec3 uranium_Center;\n" : "")));
   }

   /** Where the pack reads the texture of a block, it gets that of the land. One that does it in some other way only sees the grain. */
   private static String paint(String source) {
      String shared;

      try (InputStream file = PackLand.class.getResourceAsStream("/assets/uranium/shaders/include/land_paint.glsl")) {
         shared = new String(file.readAllBytes(), StandardCharsets.UTF_8);
      } catch (IOException e) {
         throw new UncheckedIOException(e);
      }

      Matcher head = HEAD.matcher(source);
      int start = head.lookingAt() ? head.end() : 0;
      return source.substring(0, start) + """
         uniform sampler2D uranium_Atlas;
         uniform sampler2D uranium_Paints;
         uniform vec3 uranium_Center;
         uniform vec3 uranium_Place;
         in vec2 uranium_Face;
         flat in int uranium_Paint;
         """ + shared + """
         // The pack still multiplies this with the average color of the land, so only what differs from that goes in here.
         vec4 uranium_texture(vec4 grain) {
             float blocks = uranium_blocks(uranium_Face);
             float plain = smoothstep(0.35, 0.8, blocks);
             if (uranium_Center.z <= 0.0 || uranium_Paint < 0 || plain >= 1.0) {
                 return grain;
             }
             vec3 average = max(vec3(uranium_look_up(uranium_Paint, 5).xyz), 4.0) / 255.0;
             vec3 color = uranium_textured(uranium_Paint, uranium_Face, ivec2(uranium_Place.xz) + ivec2(uranium_Center.xy) * 16, average, blocks);
             return vec4(mix(color / average * GRAIN, grain.rgb, plain), 1.0);
         }
         vec4 uranium_texture(sampler2D from, vec2 place) {
             return uranium_texture(texture(from, place));
         }
         vec4 uranium_texture(sampler2D from, vec2 place, float bias) {
             return uranium_texture(texture(from, place, bias));
         }
         """.replace("GRAIN", String.valueOf(Grain.BRIGHT)) + SAMPLE.matcher(source.substring(start)).replaceAll("uranium_texture($1,");
   }

   private static String wrap(String source, String main) {
      return MAIN.matcher(source).replaceAll("void uranium_main()") + "\n" + main;
   }

   static void draw(Minecraft game, List<LandPatch> seen, @Nullable HiddenLand hidden, RealChunks real, LandPaints paints, Vec3 camera, Matrix4f rotation, Matrix4f projection, int bottom, boolean water) {
      ShaderInstance shader = water ? GameRenderer.getRendertypeTranslucentShader()
         : isPrepared(GameRenderer.getRendertypeSolidShader()) ? GameRenderer.getRendertypeSolidShader() : GameRenderer.getRendertypeCutoutShader();
      if (!isPrepared(shader) || seen.isEmpty() && hidden == null) {
         return;
      }

      AbstractTexture blocks = game.getTextureManager().getTexture(TextureAtlas.LOCATION_BLOCKS);
      blocks.setFilter(false, true);
      int[] textures = new int[]{real.texture(), blocks.getId(), paints.texture()};
      game.gameRenderer.lightTexture().turnOnLightLayer();
      RenderSystem.setShaderTexture(0, water ? blocks.getId() : Grain.texture());
      RenderSystem.enableDepthTest();
      RenderSystem.depthMask(true);
      if (water) {
         RenderSystem.enableBlend();
         RenderSystem.blendFuncSeparate(770, 771, 1, 771);
      } else {
         RenderSystem.disableBlend();
      }

      RenderSystem.enableCull();
      int[] before = new int[textures.length];

      for (int i = 0; i < textures.length; i++) {
         GL13.glActiveTexture(GL13.GL_TEXTURE0 + UNIT - i);
         before[i] = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
         GL11.glBindTexture(GL11.GL_TEXTURE_2D, textures[i]);
      }

      GL13.glActiveTexture(GL13.GL_TEXTURE0 + UNIT - textures.length);
      corners = corners == 0 ? GL30.glGenVertexArrays() : corners;
      GlStateManager._glBindVertexArray(corners);
      RenderSystem.getSequentialBuffer(VertexFormat.Mode.QUADS).bind(LandPatch.MOST * 6);
      ShaderInstance whole = WHOLE.get(shader);
      draw(game, shader, seen, whole != null ? LandPiece.WITH_HOLE : LandPiece.DRAWN, real, camera, rotation, projection, bottom, water);
      if (whole != null) {
         draw(game, whole, seen, LandPiece.WHOLE, real, camera, rotation, projection, bottom, water);
      }

      GL11.glBindTexture(GL31.GL_TEXTURE_BUFFER, 0);
      if (hidden != null) {
         hidden.ask(rotation, projection);
      }

      for (int i = 0; i < textures.length; i++) {
         GL13.glActiveTexture(GL13.GL_TEXTURE0 + UNIT - i);
         GL11.glBindTexture(GL11.GL_TEXTURE_2D, before[i]);
      }

      GL13.glActiveTexture(GlStateManager._getActiveTexture());
      VertexBuffer.unbind();
      shader.clear();
      if (water) {
         RenderSystem.disableBlend();
         RenderSystem.defaultBlendFunc();
      }
   }

   private static void draw(Minecraft game, ShaderInstance shader, List<LandPatch> seen, int which, RealChunks real, Vec3 camera, Matrix4f rotation, Matrix4f projection, int bottom, boolean water) {
      shader.PROJECTION_MATRIX.set(projection);
      shader.MODEL_VIEW_MATRIX.set(rotation);
      shader.apply();

      for (int i = 0; i < NAMES.length; i++) {
         GL20.glUniform1i(GL20.glGetUniformLocation(shader.getId(), NAMES[i]), UNIT - i);
      }

      // Oculus may have used another place in between
      GL13.glActiveTexture(GL13.GL_TEXTURE0 + UNIT - NAMES.length + 1);
      TextureAtlasSprite surface = game.getBlockRenderer().getBlockModel(Blocks.WATER.defaultBlockState()).getParticleIcon();
      GL20.glUniform4f(GL20.glGetUniformLocation(shader.getId(), "uranium_Surface"), surface.getU0(), surface.getV0(), surface.getU1(), surface.getV1());
      GL20.glUniform2f(GL20.glGetUniformLocation(shader.getId(), "uranium_Blocks"), ShaderPack.number(Blocks.OAK_LEAVES), ShaderPack.number(Blocks.WATER));
      int chunkX = SectionPos.blockToSectionCoord(camera.x);
      int chunkZ = SectionPos.blockToSectionCoord(camera.z);
      int center = GL20.glGetUniformLocation(shader.getId(), "uranium_Center");
      int place = GL20.glGetUniformLocation(shader.getId(), "uranium_Place");
      int offset = GL20.glGetUniformLocation(shader.getId(), "uranium_Offset");
      GL20.glUniform3f(center, chunkX & 127, chunkZ & 127, real.reach());

      for (LandPatch patch : seen) {
         if ((patch.drawn & which) != 0) {
            shader.CHUNK_OFFSET.set((float)(patch.x - camera.x), (float)-camera.y, (float)(patch.z - camera.z));
            shader.CHUNK_OFFSET.upload();
            GL11.glBindTexture(GL31.GL_TEXTURE_BUFFER, patch.texture());
            GL20.glUniform3f(offset, (float)(patch.x - camera.x), (float)-camera.y, (float)(patch.z - camera.z));
            GL20.glUniform3f(place, patch.x - (chunkX << 4), -bottom, patch.z - (chunkZ << 4));
            patch.draw(camera, which, water);
         }
      }

      GL20.glUniform3f(center, 0.0F, 0.0F, 0.0F);
      shader.CHUNK_OFFSET.set(0.0F, 0.0F, 0.0F);
   }
}