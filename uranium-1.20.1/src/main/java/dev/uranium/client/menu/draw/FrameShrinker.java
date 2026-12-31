package dev.uranium.client.menu.draw;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.NativeImage;
import dev.uranium.client.ScreenPass;
import dev.uranium.client.Shaders;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;

public final class FrameShrinker {
   private FrameShrinker() {
   }

   public static void shrink(RenderTarget from, int width, int height, Consumer<NativeImage> result) {
      if (Shaders.get("shrink") == null) {
         throw new IllegalStateException("The shader for small pictures does not work here");
      }

      TextureTarget small = new TextureTarget(width, height, false, Minecraft.ON_OSX);

      NativeImage picture;
      try {
         from.bindRead();
         Shaders.get("shrink").safeGetUniform("Flip").set(ScreenPass.VULKAN ? 1.0F : 0.0F);
         ScreenPass.draw(small, Shaders.get("shrink"), from.getColorTextureId());
         from.bindWrite(true);
         picture = Screenshot.takeScreenshot(small);
      } finally {
         small.destroyBuffers();
      }

      result.accept(picture);
   }
}
