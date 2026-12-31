package dev.uranium.client.menu.page;

import net.minecraft.client.gui.screens.Screen;
import org.lwjgl.glfw.GLFW;

public record KeyEvent(int input, int scancode, int modifiers, boolean repeat) {
   public boolean isUp() {
      return this.input == GLFW.GLFW_KEY_UP;
   }

   public boolean isDown() {
      return this.input == GLFW.GLFW_KEY_DOWN;
   }

   public boolean isLeft() {
      return this.input == GLFW.GLFW_KEY_LEFT;
   }

   public boolean isRight() {
      return this.input == GLFW.GLFW_KEY_RIGHT;
   }

   public boolean isCycleFocus() {
      return this.input == GLFW.GLFW_KEY_TAB;
   }

   public boolean isConfirmation() {
      return this.input == GLFW.GLFW_KEY_ENTER || this.input == GLFW.GLFW_KEY_KP_ENTER;
   }

   public boolean isSelection() {
      return this.isConfirmation() || this.input == GLFW.GLFW_KEY_SPACE;
   }

   public boolean isEscape() {
      return this.input == GLFW.GLFW_KEY_ESCAPE;
   }

   public boolean isPaste() {
      return Screen.isPaste(this.input);
   }

   public boolean isCopy() {
      return Screen.isCopy(this.input);
   }

   public boolean hasShiftDown() {
      return (this.modifiers & GLFW.GLFW_MOD_SHIFT) != 0;
   }

   public boolean hasControlDown() {
      return Screen.hasControlDown();
   }
}
