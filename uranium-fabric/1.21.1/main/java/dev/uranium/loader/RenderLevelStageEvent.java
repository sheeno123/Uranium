package dev.uranium.loader;

import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import org.joml.Matrix4f;

public record RenderLevelStageEvent(Stage getStage, Matrix4f getModelViewMatrix, Matrix4f getProjectionMatrix, DeltaTracker getPartialTick, Camera getCamera) {
   public enum Stage {
      AFTER_SKY,
      AFTER_CUTOUT_BLOCKS,
      AFTER_TRANSLUCENT_BLOCKS,
      AFTER_LEVEL
   }
}
