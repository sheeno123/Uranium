package dev.uranium.loader;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.world.level.material.FogType;

public final class ViewportEvent {
   private ViewportEvent() {
   }

   public static final class RenderFog {
      private final Camera camera;
      private final FogRenderer.FogMode mode;
      private float near;
      private float far;

      public RenderFog(Camera camera, FogRenderer.FogMode mode) {
         this.camera = camera;
         this.mode = mode;
      }

      public Camera getCamera() {
         return this.camera;
      }

      public FogRenderer.FogMode getMode() {
         return this.mode;
      }

      public FogType getType() {
         return this.camera.getFluidInCamera();
      }

      public void setNearPlaneDistance(float near) {
         this.near = near;
      }

      public void setFarPlaneDistance(float far) {
         this.far = far;
      }

      /** Forge uses the two distances only when somebody cancels. */
      public void setCanceled(boolean canceled) {
         if (canceled) {
            RenderSystem.setShaderFogStart(this.near);
            RenderSystem.setShaderFogEnd(this.far);
         }
      }
   }
}
