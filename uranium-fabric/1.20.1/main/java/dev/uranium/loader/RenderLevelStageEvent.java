package dev.uranium.loader;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import org.joml.Matrix4f;

public record RenderLevelStageEvent(Stage getStage, PoseStack getPoseStack, Matrix4f getProjectionMatrix, float getPartialTick, Camera getCamera) {
   public enum Stage {
      AFTER_SKY,
      AFTER_CUTOUT_BLOCKS,
      AFTER_TRANSLUCENT_BLOCKS,
      AFTER_LEVEL
   }
}
