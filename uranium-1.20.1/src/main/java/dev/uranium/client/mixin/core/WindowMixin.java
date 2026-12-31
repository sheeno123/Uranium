package dev.uranium.client.mixin.core;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.platform.Window;
import com.sun.jna.Pointer;
import com.sun.jna.platform.win32.GDI32;
import com.sun.jna.platform.win32.User32;
import com.sun.jna.platform.win32.WinDef;
import com.sun.jna.platform.win32.WinGDI;
import net.minecraft.Util;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWNativeWin32;
import org.lwjgl.glfw.GLFWVidMode;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * With VulkanMod, the driver of AMD crashes as soon as Windows shows the window directly, without mixing it with others first.
 * That happens when nothing else is to be seen, in real fullscreen and without a frame, and also with all of Uranium switched off.
 * Windows never does it for a window that leaves something of the screen free. The call is one that VulkanMod adds, so nothing happens without it.
 */
@Mixin(value = Window.class, priority = 1500)
abstract class WindowMixin {
   @Shadow
   private int width;
   @Shadow
   private int height;

   @WrapOperation(
      method = "setMode",
      at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/platform/Window;vulkanmod$setWindowMonitor(JIIIII)V", remap = false),
      require = 0
   )
   private void uranium$withoutFrame(Window window, long monitor, int x, int y, int width, int height, int refreshRate, Operation<Void> original) {
      GLFWVidMode screen = GLFW.glfwGetVideoMode(monitor == 0L ? GLFW.glfwGetPrimaryMonitor() : monitor);
      // VulkanMod can also do without the frame itself
      boolean covers = screen != null && (monitor != 0L || x == 0 && y == 0 && width >= screen.width() && height >= screen.height());
      if (Util.getPlatform() == Util.OS.WINDOWS) {
         uranium$leavePixelFree(window, covers ? screen : null);
      }

      if (!covers) {
         original.call(window, monitor, x, y, width, height, refreshRate);
      } else {
         GLFW.glfwSetWindowAttrib(window.getWindow(), GLFW.GLFW_DECORATED, GLFW.GLFW_FALSE);
         // only now, taking the frame away already tells the game a new size
         this.width = screen.width();
         this.height = screen.height();
         original.call(window, 0L, 0, 0, this.width, this.height, GLFW.GLFW_DONT_CARE);
      }
   }

   /** Half way up the left edge, as clicks go through it, and in the corners other windows have their buttons. */
   @Unique
   private static void uranium$leavePixelFree(Window window, GLFWVidMode screen) {
      WinDef.HRGN shape = null;
      if (screen != null) {
         shape = GDI32.INSTANCE.CreateRectRgn(0, 0, screen.width(), screen.height());
         WinDef.HRGN pixel = GDI32.INSTANCE.CreateRectRgn(0, screen.height() / 2, 1, screen.height() / 2 + 1);
         GDI32.INSTANCE.CombineRgn(shape, shape, pixel, WinGDI.RGN_DIFF);
         GDI32.INSTANCE.DeleteObject(pixel);
      }

      // from here on, the shape belongs to Windows
      User32.INSTANCE.SetWindowRgn(new WinDef.HWND(new Pointer(GLFWNativeWin32.glfwGetWin32Window(window.getWindow()))), shape, true);
   }
}