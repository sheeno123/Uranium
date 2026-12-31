package dev.uranium.client.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.geom.ModelPart;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

/** The faces of a model box share their 8 corners, so each corner is moved into place once and not once per face. Only for the render thread. */
public final class CubeCorners {
   private static final int CORNERS = 8;
   private static final Vector3f[] KNOWN = new Vector3f[CORNERS];
   private static final Vector4f[] MOVED = new Vector4f[CORNERS];
   private static final Vector3f NORMAL = new Vector3f();
   private static final Vector4f EXTRA = new Vector4f();

   static {
      for (int i = 0; i < CORNERS; i++) {
         MOVED[i] = new Vector4f();
      }
   }

   private CubeCorners() {
   }

   public static void write(
      ModelPart.Polygon[] polygons, PoseStack.Pose pose, VertexConsumer builder, int light, int overlay, float red, float green, float blue, float alpha
   ) {
      Matrix4f place = pose.pose();
      Matrix3f turn = pose.normal();
      int known = 0;

      for (ModelPart.Polygon polygon : polygons) {
         Vector3f normal = turn.transform(NORMAL.set(polygon.normal));
         float normalX = normal.x();
         float normalY = normal.y();
         float normalZ = normal.z();

         for (ModelPart.Vertex vertex : polygon.vertices) {
            Vector3f corner = vertex.pos;
            int i = 0;

            while (i < known && KNOWN[i] != corner) {
               i++;
            }

            Vector4f moved;
            if (i < known) {
               moved = MOVED[i];
            } else {
               // boxes of other mods may have more corners
               moved = known < CORNERS ? MOVED[known] : EXTRA;
               if (known < CORNERS) {
                  KNOWN[known++] = corner;
               }

               place.transform(moved.set(corner.x() / 16.0F, corner.y() / 16.0F, corner.z() / 16.0F, 1.0F));
            }

            builder.vertex(moved.x(), moved.y(), moved.z(), red, green, blue, alpha, vertex.u, vertex.v, overlay, light, normalX, normalY, normalZ);
         }
      }
   }
}
