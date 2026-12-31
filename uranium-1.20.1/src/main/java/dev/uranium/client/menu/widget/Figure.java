package dev.uranium.client.menu.widget;

import dev.uranium.client.menu.motion.Motion;
import org.jetbrains.annotations.Nullable;

public final class Figure {
   private static final double RADIANS_PER_PIXEL = 0.03;
   private static final double EASE = 5.0;
   private static final double EASE_WHILE_DRAGGED = 20.0;
   private @Nullable Picture skin;
   private @Nullable Picture cape;
   private boolean slim;
   private final boolean[] outer = new boolean[]{true, true, true, true, true, true};
   private double yaw = Motion.figureTurn(false, 0.0, false);
   private double dragStart;
   private double yawAtDragStart;
   private @Nullable Double turnedTo;
   private boolean dragging;

   public void wear(@Nullable Picture skin, boolean slim, @Nullable Picture cape) {
      this.skin = skin;
      this.slim = slim;
      this.cape = cape;
   }

   public void showOuter(Figure.Part part, boolean shown) {
      this.outer[part.ordinal()] = shown;
   }

   public boolean showsOuter(Figure.Part part) {
      return this.outer[part.ordinal()];
   }

   public @Nullable Picture skin() {
      return this.skin;
   }

   public @Nullable Picture cape() {
      return this.cape;
   }

   public boolean isSlim() {
      return this.slim;
   }

   public double yaw() {
      return this.yaw;
   }

   public void setYaw(double yaw) {
      this.yaw = yaw;
   }

   public void startDrag(double pointerX) {
      this.dragging = true;
      this.dragStart = pointerX;
      this.yawAtDragStart = this.yaw;
   }

   public void drag(double pointerX) {
      if (this.dragging) {
         this.turnedTo = this.yawAtDragStart + (pointerX - this.dragStart) * 0.03;
      }
   }

   public void endDrag() {
      this.dragging = false;
   }

   public void letGo() {
      this.turnedTo = null;
      this.dragging = false;
   }

   public void turn(double seconds, boolean showBack, double time, boolean motion) {
      double difference;
      double ease;
      if (this.turnedTo != null) {
         difference = this.turnedTo - this.yaw;
         ease = 20.0;
      } else {
         difference = Motion.mod(Motion.figureTurn(showBack, time, motion) - this.yaw + Math.PI, Math.PI * 2) - Math.PI;
         ease = 5.0;
      }

      this.yaw = this.yaw + difference * (motion ? Math.min(1.0, seconds * ease) : 1.0);
   }

   public enum Part {
      HEAD,
      BODY,
      RIGHT_ARM,
      LEFT_ARM,
      RIGHT_LEG,
      LEFT_LEG;
   }
}
