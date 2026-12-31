package dev.uranium.client.distant;

import com.mojang.blaze3d.shaders.Uniform;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexBuffer;
import dev.uranium.Uranium;
import dev.uranium.client.ScreenPass;
import dev.uranium.client.ShaderPack;
import dev.uranium.client.Shaders;
import dev.uranium.client.look.Look;
import dev.uranium.client.sky.Fog;
import dev.uranium.distant.KnownLand;
import dev.uranium.distant.LandView;
import dev.uranium.module.Choices;
import dev.uranium.module.UraniumMixinPlugin;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import net.minecraft.Util;
import net.minecraft.client.Camera;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.event.level.LevelEvent;
import org.jetbrains.annotations.Nullable;
import org.joml.FrustumIntersection;
import org.joml.Matrix4f;

/** Land beyond the loaded chunks. It is drawn right after the sky, and everything real goes on top of it. */
public final class DistantLand {
   private static final String NAME = "distant";
   private static final Choices CHOICES = UraniumMixinPlugin.states().choices();
   private static final long UPLOAD_NANOS = 3_000_000L;
   private static final int CLOUDS = 512;
   private static boolean on = CHOICES.get(NAME, false);
   private static boolean broken;
   private static @Nullable DistantLand current;
   private final ClientLevel level;
   private final KnownLand known;
   private final Explorer explorer;
   private final LandWorkers workers;
   private final RealChunks real = new RealChunks();
   private final LandPaints paints = new LandPaints();
   private final @Nullable HiddenLand hidden = HiddenLand.create();
   private final Long2ObjectOpenHashMap<LandPiece> pieces = new Long2ObjectOpenHashMap<>();
   private final Map<List<LandPiece>, LandPatch> patches = new HashMap<>();
   /** What to draw once all of it is on the graphics card. Until then the last choice stays, or there would be holes. */
   private @Nullable List<List<LandPiece>> coming;
   private List<LandPatch> chosen = List.of();
   private Vec3 chosenAt = Vec3.ZERO;
   private boolean forPack;
   private final int blend = Minecraft.getInstance().options.biomeBlendRadius().get();
   /** Packs draw water after everything solid. */
   private @Nullable Runnable water;
   private long nextChoice;
   private int turn;
   private int missing = Integer.MAX_VALUE;
   private double share;

   private DistantLand(Minecraft game, ClientLevel level) {
      this.level = level;
      ServerLevel seed = game.getSingleplayerServer() == null ? null : game.getSingleplayerServer().getLevel(level.dimension());
      Path folder = game.gameDirectory.toPath();
      String dimension = level.dimension().location().toString();
      if (seed != null) {
         String name = seed.getServer().getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize().getFileName().toString();
         folder = LandFolders.worldDimension(folder, name, BiomeManager.obfuscateSeed(seed.getSeed()), dimension);
      } else {
         folder = LandFolders.serverDimension(folder, game.getCurrentServer() == null ? "unknown" : game.getCurrentServer().ip, dimension);
      }

      this.known = new KnownLand(folder, seed == null, level.registryAccess().lookupOrThrow(Registries.BIOME));
      this.explorer = new Explorer(level, this.known);
      this.workers = new LandWorkers(seed, this.known, new BlockPalette(this.paints));
   }

   public static boolean isAvailable() {
      return UraniumMixinPlugin.states().isOn("distant.land");
   }

   public static boolean isOn() {
      return on && isAvailable();
   }

   public static void turn(boolean on) {
      DistantLand.on = on;
      broken = false;
      if (!on) {
         stop();
      }

      try {
         CHOICES.set(NAME, on, false);
      } catch (IOException e) {
         Uranium.LOGGER.error("Could not save the choice for distant land", e);
      }
   }

   public static boolean isShown() {
      return current != null && !current.chosen.isEmpty();
   }

   /** With a shader pack, land is drawn between real blocks and shares their depth. */
   public static float depthFar(float usual) {
      return isShown() && current.forPack ? Math.max(usual, far()) : usual;
   }

   public static int sight(int usual) {
      return isShown() && current.forPack ? Math.max(usual, Range.blocks()) : usual;
   }

   private static float far() {
      return Range.blocks() * 1.5F + 1024.0F;
   }

   /** How many tiles are still to come before everything is as fine as it should be. */
   public static int missing() {
      return current == null ? Integer.MAX_VALUE : current.missing;
   }

   /** Whether a loading screen should stay because the land is not there yet. Only where the world can pause for it. */
   public static boolean isComing() {
      Minecraft game = Minecraft.getInstance();
      if (!isOn() || broken || !game.hasSingleplayerServer() || game.getSingleplayerServer().isPublished() || game.level == null || !hasLand(game.level)) {
         return false;
      }

      return current == null || current.level != game.level || current.missing > 0 || current.coming != null;
   }

   /** From 0 to 1. */
   public static double share() {
      return current == null ? 0.0 : current.share;
   }

   private static boolean hasLand(ClientLevel level) {
      return !level.dimensionType().hasCeiling() && level.dimensionType().hasSkyLight();
   }

   static void rangeChanged() {
      detailChanged();
   }

   static void detailChanged() {
      if (current != null) {
         current.nextChoice = 0L;
      }
   }

   /** Also after other resource packs are chosen: the colors come from the textures. */
   public static void stop() {
      if (current != null) {
         DistantLand land = current;
         current = null;
         land.workers.close();
         land.explorer.close();
         // a world also ends on the server's thread, where the graphics card cannot be used
         if (RenderSystem.isOnRenderThread()) {
            land.free();
         } else {
            RenderSystem.recordRenderCall(land::free);
         }
      }
   }

   private void free() {
      this.patches.values().forEach(LandPatch::close);
      this.real.close();
      this.paints.close();
      if (this.hidden != null) {
         this.hidden.close();
      }
   }

   public static void deleteWorld(Path world) {
      LandFolders.deleteWorld(Minecraft.getInstance().gameDirectory.toPath(), world);
   }

   public static void leaveWorld(LevelEvent.Unload event) {
      if (current != null && (event.getLevel() == current.level || !event.getLevel().isClientSide())) {
         stop();
      }
   }

   public static void leaveChunk(ChunkEvent.Unload event) {
      if (current != null && event.getLevel() == current.level && event.getChunk() instanceof LevelChunk chunk) {
         current.explorer.leave(chunk);
      }
   }

   private static float seam(Minecraft game) {
      return game.options.getEffectiveRenderDistance() * 16.0F;
   }

   /** Real chunks no longer have to fade out before the land begins. */
   public static void moveFog(ViewportEvent.RenderFog event) {
      if (isShown() && Fog.isOn() && event.getMode() == FogRenderer.FogMode.FOG_TERRAIN && isClear(event.getCamera())) {
         event.setNearPlaneDistance(seam(Minecraft.getInstance()));
         event.setFarPlaneDistance(Range.blocks());
         event.setCanceled(true);
      }
   }

   private static boolean isClear(Camera camera) {
      return camera.getFluidInCamera() == FogType.NONE && !Fog.isBlind(camera.getEntity());
   }

   public static void draw(RenderLevelStageEvent event) {
      Minecraft game = Minecraft.getInstance();
      boolean pack = ShaderPack.isOn();
      boolean water = event.getStage() == RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS && current != null && current.water != null && !ShaderPack.isInShadowPass();
      if (!water && event.getStage() != (pack ? RenderLevelStageEvent.Stage.AFTER_CUTOUT_BLOCKS : RenderLevelStageEvent.Stage.AFTER_SKY)
         || pack && ShaderPack.isInShadowPass() || !isOn() || broken || game.level == null || game.getOverlay() != null) {
         return;
      }

      if (Shaders.get("distant_land") == null || !hasLand(game.level)) {
         stop();
         return;
      }

      try {
         if (water) {
            current.water.run();
            current.water = null;
            return;
         }

         if (current == null || current.level != game.level || current.blend != game.options.biomeBlendRadius().get()) {
            stop();
            current = new DistantLand(game, game.level);
         }

         if (current.forPack != pack) {
            // the vertices are different ones
            current.forPack = pack;
            current.patches.values().forEach(LandPatch::close);
            current.patches.clear();
            current.chosen = List.of();
            current.coming = null;
            current.water = null;
            current.nextChoice = 0L;
         }

         current.update(game, new FrustumIntersection(new Matrix4f(event.getProjectionMatrix()).mul(event.getPoseStack().last().pose())), event.getCamera().getPosition());
         if (isClear(event.getCamera())) {
            current.draw(game, event);
         }
      } catch (RuntimeException | LinkageError e) {
         broken = true;
         Uranium.LOGGER.error("Distant land does not work here, so it is off until you switch it on again", e);
         stop();
      }
   }

   private void update(Minecraft game, FrustumIntersection sight, Vec3 camera) {
      int chunkX = SectionPos.blockToSectionCoord(camera.x);
      int chunkZ = SectionPos.blockToSectionCoord(camera.z);
      int distance = game.options.getEffectiveRenderDistance();
      this.explorer.update(chunkX, chunkZ, distance);
      this.real.update(this.level, game.levelRenderer, camera, distance);
      LandWorkers.Made made;

      while ((made = this.workers.made.poll()) != null) {
         this.workers.taken(made);
         this.pieces.put(made.key(), new LandPiece(made.key(), made.quads(), made.version()));
         this.nextChoice = Math.min(this.nextChoice, Util.getMillis() + 50L);
      }

      long now = Util.getMillis();
      if (this.coming == null && (now >= this.nextChoice || this.chosenAt.distanceToSqr(camera) > 256.0)) {
         this.nextChoice = now + 500L;
         this.chosenAt = camera;
         if (game.hasSingleplayerServer() && !(game.screen instanceof ReceivingLevelScreen) && this.real.isWaiting(this.level, camera)) {
            this.workers.slowDown();
         }

         this.choose(game, camera);
      }

      this.upload(camera);
   }

   private void upload(Vec3 camera) {
      if (this.coming == null) {
         return;
      }

      long end = Util.getNanos() + (Minecraft.getInstance().screen instanceof ReceivingLevelScreen ? 30L : 1L) * UPLOAD_NANOS;

      for (List<LandPiece> pieces : this.coming) {
         if (!this.patches.containsKey(pieces)) {
            if (Util.getNanos() >= end) {
               return;
            }

            this.patches.put(pieces, new LandPatch(pieces, this.paints, this.forPack));
         }
      }

      LandView view = new LandView(camera.x, camera.z, 0.0, 0, 1);
      this.chosen = new ArrayList<>(this.coming.stream().map(this.patches::get).toList());
      this.chosen.sort(Comparator.comparingDouble(patch -> distance(view, patch)));
      this.coming = null;
      Set<LandPatch> used = new HashSet<>(this.chosen);
      this.patches.values().removeIf(patch -> {
         boolean unused = !used.contains(patch);
         if (unused) {
            patch.close();
         }

         return unused;
      });
   }

   private static double distance(LandView view, LandPatch patch) {
      return view.distance(LandView.level(patch.key), LandView.tileX(patch.key), LandView.tileZ(patch.key));
   }

   private void choose(Minecraft game, Vec3 camera) {
      double pixels = game.getWindow().getHeight() / 2.0 / Math.tan(Math.toRadians(game.options.fov().get()) / 2.0);
      int detail = (int)Math.max(32.0, pixels / Detail.most());
      LandView view = new LandView(camera.x, camera.z, Math.max(0.0, camera.y - this.level.getSeaLevel()), Range.blocks(), detail);
      Choice choice = new Choice(view);
      this.turn++;
      view.visit(choice);
      this.coming = LandPatch.together(choice.chosen);
      this.missing = choice.missing.size();
      this.share = Math.max(this.share, (double)choice.chosen.size() / Math.max(1, choice.chosen.size() + this.missing));
      choice.missing.sort(Comparator.comparingDouble(Missing::urgency).reversed());
      LongArrayList keys = new LongArrayList();
      choice.missing.forEach(tile -> keys.add(tile.key));
      keys.addAll(choice.old);
      keys.addAll(choice.later);
      this.workers.want(keys.toLongArray());
      if (this.pieces.size() > 2 * choice.chosen.size() + 1024) {
         this.pieces.values().removeIf(piece -> piece.used < this.turn - 20);
      }
   }

   private void draw(Minecraft game, RenderLevelStageEvent event) {
      if (this.chosen.isEmpty()) {
         return;
      }

      Vec3 camera = event.getCamera().getPosition();
      Matrix4f rotation = event.getPoseStack().last().pose();
      Matrix4f projection = event.getProjectionMatrix();
      Matrix4f further = this.forPack ? projection : withPlanes(projection, this.real.isAroundCamera() ? 8.0F : 0.5F, far());
      FrustumIntersection sight = new FrustumIntersection(new Matrix4f(further).mul(rotation));
      List<LandPatch> seen = new ArrayList<>();
      boolean checked = this.forPack && this.hidden != null;
      if (checked) {
         this.hidden.begin();
      }

      for (LandPatch patch : this.chosen) {
         float x = (float)(patch.x - camera.x);
         float z = (float)(patch.z - camera.z);
         if (sight.testAab(x, (float)(patch.bottom - camera.y), z, x + patch.size, (float)(patch.top - camera.y), z + patch.size)) {
            patch.drawn = 0;

            for (LandPiece piece : patch.pieces) {
               boolean drawn = isInSight(sight, camera, piece) && !this.real.covers(piece.key) && !(checked && this.hidden.hides(piece, camera));
               piece.drawn = !drawn ? 0 : this.real.touches(piece.key) ? LandPiece.WITH_HOLE : LandPiece.WHOLE;
               patch.drawn |= piece.drawn;
            }

            if (patch.drawn != 0) {
               seen.add(patch);
            }
         }
      }

      if (this.forPack) {
         Matrix4f turned = new Matrix4f(rotation);
         Matrix4f projected = new Matrix4f(projection);
         int bottom = this.level.getMinBuildHeight();
         PackLand.draw(game, seen, this.hidden, this.real, this.paints, camera, turned, projected, bottom, false);
         this.water = () -> PackLand.draw(game, seen.stream().filter(LandPatch::hasWater).toList(), null, this.real, this.paints, camera, turned, projected, bottom, true);
         return;
      }

      RenderSystem.setShaderFogStart(Fog.isOn() ? seam(game) : 1.0E9F);
      RenderSystem.setShaderFogEnd(Fog.isOn() ? Range.blocks() : 2.0E9F);
      game.gameRenderer.lightTexture().turnOnLightLayer();
      AbstractTexture blocks = game.getTextureManager().getTexture(TextureAtlas.LOCATION_BLOCKS);
      blocks.setFilter(false, true);
      RenderSystem.setShaderTexture(0, this.real.texture());
      RenderSystem.setShaderTexture(1, blocks.getId());
      RenderSystem.setShaderTexture(3, this.paints.texture());
      RenderSystem.enableDepthTest();
      RenderSystem.depthMask(true);
      RenderSystem.disableBlend();
      RenderSystem.enableCull();
      LandView view = new LandView(camera.x, camera.z, 0.0, Range.blocks(), 1);
      // from the camera to the furthest corner of the real chunks, and to where a block is as small as a pixel
      double hole = (this.real.reach() + 1) * 16 * 1.5;
      double painted = 0.8 * projection.m11() * game.getWindow().getHeight() / 2.0;
      this.draw(seen, camera, rotation, further, event, patch -> {
         double distance = distance(view, patch);
         return distance < hole ? "distant_land" : distance < painted ? "distant_land_whole" : "distant_land_far";
      });
      // from here on the game counts the depth from its own planes, and only clouds can still get behind this land
      ScreenPass.clearDepth();
      RenderSystem.disableBlend();
      RenderSystem.colorMask(false, false, false, false);
      // nothing below the camera can be in front of clouds above it
      double lowest = game.options.getCloudsType() == CloudStatus.OFF ? Double.MAX_VALUE : Math.min(camera.y, this.level.effects().getCloudHeight());
      List<LandPatch> near = seen.stream()
         .filter(patch -> distance(view, patch) < hole || distance(view, patch) < CLOUDS && (Look.isOn() || patch.top > lowest))
         .toList();
      // real blocks at the same height have to win
      this.draw(near, camera.add(0.0, 0.1, 0.0), rotation, projection, event, patch -> distance(view, patch) < hole ? "distant_land" : "distant_land_far");
      RenderSystem.colorMask(true, true, true, true);
      RenderSystem.defaultBlendFunc();
      VertexBuffer.unbind();
   }

   private void draw(List<LandPatch> patches, Vec3 camera, Matrix4f rotation, Matrix4f projection, RenderLevelStageEvent event, Function<LandPatch, String> look) {
      int chunkX = SectionPos.blockToSectionCoord(camera.x);
      int chunkZ = SectionPos.blockToSectionCoord(camera.z);
      ShaderInstance shader = null;

      for (LandPatch patch : patches) {
         ShaderInstance next = Shaders.get(look.apply(patch));
         if (next != shader) {
            if (shader != null) {
               shader.clear();
            }

            shader = next;
            shader.safeGetUniform("Center").set((float)(chunkX & 127), (float)(chunkZ & 127), (float)this.real.reach());
            Look.light(shader, event);
            if (!ScreenPass.VULKAN) {
               for (int i = 0; i < 4; i++) {
                  shader.setSampler("Sampler" + i, RenderSystem.getShaderTexture(i));
               }

               shader.MODEL_VIEW_MATRIX.set(rotation);
               shader.PROJECTION_MATRIX.set(projection);
               shader.FOG_START.set(RenderSystem.getShaderFogStart());
               shader.FOG_END.set(RenderSystem.getShaderFogEnd());
               shader.FOG_COLOR.set(RenderSystem.getShaderFogColor());
               shader.apply();
            }
         }

         set(shader, "Offset", (float)(patch.x - camera.x), (float)-camera.y, (float)(patch.z - camera.z));
         set(shader, "Place", patch.x - (chunkX << 4), -this.level.getMinBuildHeight(), patch.z - (chunkZ << 4));
         patch.buffer.bind();
         if (ScreenPass.VULKAN) {
            patch.buffer.drawWithShader(rotation, projection, shader);
         } else {
            patch.draw(camera, LandPiece.DRAWN, false);
         }
      }

      if (shader != null) {
         shader.clear();
      }
   }

   /** Not every one of the shaders needs all of them. */
   private static void set(ShaderInstance shader, String name, float x, float y, float z) {
      Uniform uniform = shader.getUniform(name);
      if (uniform != null) {
         uniform.set(x, y, z);
         if (!ScreenPass.VULKAN) {
            uniform.upload();
         }
      }
   }
   private static boolean isInSight(FrustumIntersection sight, Vec3 camera, LandPiece piece) {
      int size = 32 << LandView.level(piece.key);
      float x = (float)(piece.x - camera.x);
      float z = (float)(piece.z - camera.z);
      return sight.testAab(x, (float)(piece.quads.bottom() - camera.y), z, x + size, (float)(piece.quads.top() - camera.y), z + size);
   }

   /** The same picture with other planes. Depth is always some a * w + b, also with the bobbing of the view in it. */
   static Matrix4f withPlanes(Matrix4f projection, float near, float far) {
      float length = projection.m03() * projection.m03() + projection.m13() * projection.m13() + projection.m23() * projection.m23();
      float a = (projection.m02() * projection.m03() + projection.m12() * projection.m13() + projection.m22() * projection.m23()) / length;
      float b = projection.m32() - a * projection.m33();
      // OpenGL counts from -1 to 1 and has twice the near plane there, Vulkan counts from 0
      boolean fromZero = -b < 0.075F;
      float newA = fromZero ? far / (far - near) : (far + near) / (far - near);
      float newB = (fromZero ? -1.0F : -2.0F) * far * near / (far - near);
      Matrix4f result = new Matrix4f(projection);
      result.m02(newA * projection.m03()).m12(newA * projection.m13()).m22(newA * projection.m23()).m32(newA * projection.m33() + newB);
      return result;
   }

   private record Missing(long key, double urgency) {
   }

   private final class Choice implements LandView.Visitor {
      private final LandView view;
      private final List<LandPiece> chosen = new ArrayList<>();
      private final List<Missing> missing = new ArrayList<>();
      private final LongArrayList old = new LongArrayList();
      private final LongArrayList later = new LongArrayList();

      Choice(LandView view) {
         this.view = view;
      }

      @Override
      public boolean isReady(long key) {
         LandPiece piece = DistantLand.this.pieces.get(key);
         if (piece != null) {
            if (piece.used != DistantLand.this.turn && piece.version < DistantLand.this.known.changedAt(key)) {
               this.old.add(key);
            }

            piece.used = DistantLand.this.turn;
            return true;
         } else if (DistantLand.this.real.covers(key)) {
            this.later.add(key);
            return true;
         } else {
            return false;
         }
      }

      @Override
      public void draw(long key) {
         LandPiece piece = DistantLand.this.pieces.get(key);
         if (piece != null) {
            this.chosen.add(piece);
         }
      }

      @Override
      public void missing(long key, double distance) {
         int level = LandView.level(key);
         boolean first = level == this.view.coarsest();
         this.missing.add(new Missing(key, first ? Double.MAX_VALUE : (1 << level) / Math.max(1.0, Math.hypot(distance, this.view.height()))));
      }
   }
}