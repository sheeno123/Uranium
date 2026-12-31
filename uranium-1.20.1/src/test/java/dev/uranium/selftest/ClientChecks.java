package dev.uranium.selftest;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.uranium.client.entity.OutOfSight;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.joml.Vector4f;

final class ClientChecks {
   static void models(Minecraft game) {
      int[] counts = new int[2];

      for (ModelLayerLocation layer : List.of(ModelLayers.VILLAGER, ModelLayers.ZOMBIE, ModelLayers.PLAYER, ModelLayers.ENDER_DRAGON, ModelLayers.HORSE, ModelLayers.AXOLOTL)) {
         ModelPart model = game.getEntityModels().bakeLayer(layer);
         model.setRotation(0.3F, 1.1F, -0.7F);
         PoseStack pose = new PoseStack();
         pose.translate(3.3, -2.1, 7.7);
         pose.scale(1.3F, 0.7F, -1.1F);
         model.visit(pose, (at, name, index, cube) -> {
            Recorder fast = new Recorder();
            cube.compile(at, fast, 15728880, 655360, 0.9F, 0.8F, 0.7F, 0.6F);
            Recorder slow = new Recorder();

            for (ModelPart.Polygon polygon : cube.polygons) {
               Vector3f normal = at.normal().transform(new Vector3f(polygon.normal));

               for (ModelPart.Vertex vertex : polygon.vertices) {
                  Vector4f place = at.pose().transform(new Vector4f(vertex.pos.x() / 16.0F, vertex.pos.y() / 16.0F, vertex.pos.z() / 16.0F, 1.0F));
                  slow.vertex(place.x(), place.y(), place.z(), 0.9F, 0.8F, 0.7F, 0.6F, vertex.u, vertex.v, 655360, 15728880, normal.x(), normal.y(), normal.z());
               }
            }

            counts[0]++;
            counts[1] += fast.numbers.equals(slow.numbers) && !fast.numbers.isEmpty() ? 0 : 1;
         });
      }

      SelfTest.expect("mob models", counts[1] == 0 && counts[0] > 40, counts[1] + " of " + counts[0] + " boxes wrong");
   }

   static void sight(Minecraft game) {
      Vec3 camera = game.gameRenderer.getMainCamera().getPosition();
      int hidden = 0;
      int wrong = 0;
      int all = 0;

      for (Entity entity : game.level.entitiesForRendering()) {
         all++;
         if (OutOfSight.isHidden(entity.getBoundingBoxForCulling().inflate(0.5), camera.x, camera.y, camera.z)) {
            hidden++;
            wrong += game.player.hasLineOfSight(entity) ? 1 : 0;
         }
      }

      SelfTest.expect("out of sight", wrong == 0, wrong + " visible mobs hidden, " + hidden + " of " + all + " hidden");
      SelfTest.LINES.add("INFO " + game.levelRenderer.getEntityStatistics());
   }

   private static final class Recorder implements VertexConsumer {
      private final List<Float> numbers = new ArrayList<>();

      @Override
      public void vertex(float x, float y, float z, float r, float g, float b, float a, float u, float v, int overlay, int light, float nx, float ny, float nz) {
         this.numbers.addAll(List.of(x, y, z, r, g, b, a, u, v, (float)overlay, (float)light, nx, ny, nz));
      }

      @Override
      public VertexConsumer vertex(double x, double y, double z) {
         throw new UnsupportedOperationException();
      }

      @Override
      public VertexConsumer color(int r, int g, int b, int a) {
         throw new UnsupportedOperationException();
      }

      @Override
      public VertexConsumer uv(float u, float v) {
         throw new UnsupportedOperationException();
      }

      @Override
      public VertexConsumer overlayCoords(int u, int v) {
         throw new UnsupportedOperationException();
      }

      @Override
      public VertexConsumer uv2(int u, int v) {
         throw new UnsupportedOperationException();
      }

      @Override
      public VertexConsumer normal(float x, float y, float z) {
         throw new UnsupportedOperationException();
      }

      @Override
      public void endVertex() {
      }

      @Override
      public void defaultColor(int r, int g, int b, int a) {
      }

      @Override
      public void unsetDefaultColor() {
      }
   }
}
