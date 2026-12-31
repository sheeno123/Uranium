package dev.uranium.client.menu.paint;

import dev.uranium.client.menu.motion.Motion;
import dev.uranium.client.menu.widget.Figure;
import dev.uranium.client.menu.widget.FigureView;
import dev.uranium.client.menu.widget.Picture;
import java.util.Arrays;
import org.jetbrains.annotations.Nullable;

final class FigurePainter {
   private static final double TILT = 0.16;
   private static final double COS_TILT = Math.cos(0.16);
   private static final double SIN_TILT = Math.sin(0.16);
   private static final double FIGURE_HEIGHT = 34.0;
   private static final int BELOW = 13;
   private static final float NOTHING = -1.0E9F;
   private static final int LIGHT = 65536;
   private static final int RIM = -13661665;
   private static final int RING_DOTS = 72;
   private static final double RING_RADIUS = 13.5;
   private static final double RING_FLATNESS = Math.sin(0.3);
   private double shiftX;
   private double shiftY;
   private boolean cape;
   private double cosCape;
   private double sinCape;
   private @Nullable Picture picture;
   private float[] depths = new float[0];
   private int width;
   private int height;
   private double scale;
   private double base;
   private double cosYaw;
   private double sinYaw;
   private int left;
   private int right;
   private final double[] corners = new double[9];

   void paint(Canvas canvas, FigureView view, double time, boolean motion) {
      Figure figure = view.figure();
      if (figure.skin() != null) {
         this.start(view.width(), view.height(), figure.yaw());
         this.body(figure);
         if (figure.cape() != null) {
            this.cape(figure.cape(), Motion.capeAngle(time, motion));
         }

         double centreX = view.x() + this.width / 2.0;
         double baseY = view.y() + this.base;
         canvas.aura(centreX - 10.0, baseY - this.scale * 19.0, 0.55);
         this.ring(canvas, centreX, baseY, figure.yaw(), false);
         this.rim();
         this.picture.repainted();
         canvas.picture(this.picture, 1, view.x(), view.y(), this.width, this.height, 1.0);
         this.ring(canvas, centreX, baseY, figure.yaw(), true);
         this.nameTag(canvas, view.name(), (int)centreX, view.y());
      }
   }

   private void nameTag(Canvas canvas, String name, int centreX, int y) {
      int textWidth = canvas.font().of(name);
      int x = centreX - (textWidth >> 1);
      canvas.fill(x - 3, y + 1, textWidth + 6, 11, 1449999);
      canvas.text(name, x, y + 3, 16777215, 1.0);
   }

   private void ring(Canvas canvas, double centreX, double baseY, double yaw, boolean front) {
      for (int i = 0; i < 72; i++) {
         double angle = i / 72.0 * Math.PI * 2.0 + yaw;
         double x = Math.cos(angle) * 13.5 * this.scale;
         double y = Math.sin(angle) * 13.5 * this.scale * RING_FLATNESS;
         if (y > 0.0 == front) {
            boolean large = i % 9 == 0;
            canvas.square(centreX + x, baseY + y, large ? 2 : 1, !front ? 1919508 : (large ? 6487869 : 3115551), 1.0);
         }
      }
   }

   private void start(int width, int height, double yaw) {
      if (this.picture == null || this.width != width || this.height != height) {
         this.width = width;
         this.height = height;
         this.picture = new Picture(width, height, new int[width * height]);
         this.depths = new float[width * height];
      }

      Arrays.fill(this.picture.argb(), 0);
      Arrays.fill(this.depths, -1.0E9F);
      this.scale = (height - 26) / 34.0;
      this.base = height - 13;
      this.cosYaw = Math.cos(yaw);
      this.sinYaw = Math.sin(yaw);
      this.left = width;
      this.right = 0;
   }

   private void body(Figure figure) {
      this.cape = false;
      int armWidth = figure.isSlim() ? 3 : 4;

      for (FigurePainter.Box box : FigurePainter.Box.ALL) {
         int boxWidth = box.isArm() ? armWidth : box.width;
         this.shiftX = box.isArm() ? box.x + Math.signum(box.x) * armWidth / 2.0 : box.x;
         this.shiftY = box.y;
         this.box(figure.skin(), box.u, box.v, boxWidth, box.height, box.depth, 0.0);
         if (figure.showsOuter(box.part)) {
            this.box(figure.skin(), box.outerU, box.outerV, boxWidth, box.height, box.depth, box.outerGrowth);
         }
      }
   }

   private void cape(Picture texture, double angle) {
      this.cape = true;
      this.cosCape = Math.cos(angle);
      this.sinCape = Math.sin(angle);
      this.box(texture, 0, 0, 10, 16, 1, 0.0);
   }

   private void box(Picture texture, int u, int v, int boxWidth, int boxHeight, int boxDepth, double growth) {
      double x = boxWidth / 2.0 + growth;
      double y = boxHeight / 2.0 + growth;
      double z = boxDepth / 2.0 + growth;
      this.side(texture, u + boxDepth, v + boxDepth, boxWidth, boxHeight, false, -x, y, z, x, y, z, -x, -y, z);
      this.side(texture, u + 2 * boxDepth + boxWidth, v + boxDepth, boxWidth, boxHeight, false, x, y, -z, -x, y, -z, x, -y, -z);
      this.side(texture, u, v + boxDepth, boxDepth, boxHeight, false, -x, y, -z, -x, y, z, -x, -y, -z);
      this.side(texture, u + boxDepth + boxWidth, v + boxDepth, boxDepth, boxHeight, false, x, y, z, x, y, -z, x, -y, z);
      this.side(texture, u + boxDepth, v, boxWidth, boxDepth, true, -x, y, -z, x, y, -z, -x, y, z);
   }

   private void corner(int index, double x, double y, double z) {
      double bodyX;
      double bodyY;
      double bodyZ;
      if (this.cape) {
         double hanging = y - 8.0;
         double away = z + 0.5;
         bodyX = -x;
         bodyY = 24.0 + hanging * this.cosCape - away * this.sinCape * 0.2;
         bodyZ = -2.3 - away * this.cosCape + hanging * this.sinCape;
      } else {
         bodyX = x + this.shiftX;
         bodyY = y + this.shiftY;
         bodyZ = z;
      }

      double turnedX = bodyX * this.cosYaw + bodyZ * this.sinYaw;
      double turnedZ = -bodyX * this.sinYaw + bodyZ * this.cosYaw;
      this.corners[index] = this.width / 2.0 + turnedX * this.scale;
      this.corners[index + 1] = this.base - (bodyY * COS_TILT - turnedZ * SIN_TILT) * this.scale;
      this.corners[index + 2] = turnedZ * COS_TILT + bodyY * SIN_TILT;
   }

   private void side(
      Picture texture,
      int u,
      int v,
      int sideWidth,
      int sideHeight,
      boolean top,
      double x0,
      double y0,
      double z0,
      double x1,
      double y1,
      double z1,
      double x2,
      double y2,
      double z2
   ) {
      this.corner(0, x0, y0, z0);
      this.corner(3, x1, y1, z1);
      this.corner(6, x2, y2, z2);
      double[] c = this.corners;
      double alongX = c[3] - c[0];
      double alongY = c[4] - c[1];
      double downX = c[6] - c[0];
      double downY = c[7] - c[1];
      double area = alongX * downY - alongY * downX;
      if (!(area <= 0.01)) {
         double facing = area
            / (this.scale * this.scale)
            / ((Math.abs(x1 - x0) + Math.abs(y1 - y0) + Math.abs(z1 - z0)) * (Math.abs(x2 - x0) + Math.abs(y2 - y0) + Math.abs(z2 - z0)));
         double brightness = top ? 1.08 : 0.58 + 0.44 * facing;
         double endX = c[3] + downX;
         double endY = c[4] + downY;
         int left = (int)Math.max(0.0, Math.floor(Math.min(Math.min(c[0], c[3]), Math.min(c[6], endX))));
         int upper = (int)Math.max(0.0, Math.floor(Math.min(Math.min(c[1], c[4]), Math.min(c[7], endY))));
         double right = Math.min(this.width, Math.max(Math.max(c[0], c[3]), Math.max(c[6], endX)));
         double lower = Math.min(this.height, Math.max(Math.max(c[1], c[4]), Math.max(c[7], endY)));
         this.left = Math.min(this.left, left);
         this.right = Math.max(this.right, (int)Math.ceil(right));
         int textureScale = texture.width() / 64;
         int textureWidth = texture.width();
         int start = v * textureScale * textureWidth + u * textureScale;
         int columns = sideWidth * textureScale;
         int rows = sideHeight * textureScale;
         int light = (int)Math.round(brightness * 65536.0);
         double nearnessAlong = c[5] - c[2];
         double nearnessDown = c[8] - c[2];
         double alongPerX = downY / area;
         double alongPerY = -downX / area;
         double downPerX = -alongY / area;
         double downPerY = alongX / area;
         int[] pixels = texture.argb();
         int[] result = this.picture.argb();
         float[] depths = this.depths;

         for (int y = upper; y < lower; y++) {
            double dy = y + 0.5 - c[1];
            double alongRow = dy * alongPerY;
            double downRow = dy * downPerY;
            int row = y * this.width;

            for (int x = left; x < right; x++) {
               double dx = x + 0.5 - c[0];
               double along = dx * alongPerX + alongRow;
               double down = dx * downPerX + downRow;
               if (!(along < 0.0) && !(down < 0.0) && !(along >= 1.0) && !(down >= 1.0)) {
                  float nearness = (float)(c[2] + along * nearnessAlong + down * nearnessDown);
                  if (nearness > depths[row + x]) {
                     int color = pixels[start + (int)(down * rows) * textureWidth + (int)(along * columns)];
                     if (color >>> 24 >= 128) {
                        depths[row + x] = nearness;
                        result[row + x] = 0xFF000000
                           | shade(color >> 16 & 0xFF, light) << 16
                           | shade(color >> 8 & 0xFF, light) << 8
                           | shade(color & 0xFF, light);
                     }
                  }
               }
            }
         }
      }
   }

   private static int shade(int channel, int light) {
      return Math.min(255, channel * light + 32768 >> 16);
   }

   private void rim() {
      int[] pixels = this.picture.argb();
      float[] near = this.depths;
      int from = Math.max(1, this.left - 1);
      int to = Math.min(this.width - 1, this.right + 1);

      for (int y = 1; y < this.height - 1; y++) {
         for (int x = from; x < to; x++) {
            int i = y * this.width + x;
            if (near[i] == -1.0E9F && (near[i - 1] != -1.0E9F || near[i + 1] != -1.0E9F || near[i - this.width] != -1.0E9F || near[i + this.width] != -1.0E9F)) {
               pixels[i] = -13661665;
            }
         }
      }
   }

   private enum Box {
      HEAD(Figure.Part.HEAD, 0.0, 28.0, 8, 8, 8, 0, 0, 32, 0, 0.5),
      BODY(Figure.Part.BODY, 0.0, 18.0, 8, 12, 4, 16, 16, 16, 32, 0.27),
      RIGHT_ARM(Figure.Part.RIGHT_ARM, -4.0, 18.0, 4, 12, 4, 40, 16, 40, 32, 0.27),
      LEFT_ARM(Figure.Part.LEFT_ARM, 4.0, 18.0, 4, 12, 4, 32, 48, 48, 48, 0.27),
      RIGHT_LEG(Figure.Part.RIGHT_LEG, -2.0, 6.0, 4, 12, 4, 0, 16, 0, 32, 0.27),
      LEFT_LEG(Figure.Part.LEFT_LEG, 2.0, 6.0, 4, 12, 4, 16, 48, 0, 48, 0.27);

      private static final FigurePainter.Box[] ALL = values();
      private final Figure.Part part;
      private final double x;
      private final double y;
      private final int width;
      private final int height;
      private final int depth;
      private final int u;
      private final int v;
      private final int outerU;
      private final int outerV;
      private final double outerGrowth;

      Box(Figure.Part part, double x, double y, int width, int height, int depth, int u, int v, int outerU, int outerV, double outerGrowth) {
         this.part = part;
         this.x = x;
         this.y = y;
         this.width = width;
         this.height = height;
         this.depth = depth;
         this.u = u;
         this.v = v;
         this.outerU = outerU;
         this.outerV = outerV;
         this.outerGrowth = outerGrowth;
      }

      private boolean isArm() {
         return this == RIGHT_ARM || this == LEFT_ARM;
      }
   }
}
