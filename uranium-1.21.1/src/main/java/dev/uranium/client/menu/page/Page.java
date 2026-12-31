package dev.uranium.client.menu.page;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Key;
import com.mojang.blaze3d.platform.InputConstants.Type;
import dev.uranium.client.menu.layout.Arrangement;
import dev.uranium.client.menu.layout.Frame;
import dev.uranium.client.menu.state.Menu;
import dev.uranium.client.menu.widget.FigureView;
import dev.uranium.client.menu.widget.KeyBind;
import dev.uranium.client.menu.widget.MenuItem;
import dev.uranium.client.menu.widget.Sound;
import dev.uranium.client.menu.widget.TextField;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import javax.annotation.Nullable;

public abstract class Page extends Screen {
   private static final int BLACK = -16777216;
   private static final int LINE = 9;
   private static final int TITLE_MARGIN = 12;
   protected final @Nullable Screen parent;
   protected final Menu menu;
   private final @Nullable String titleKey;
   private final String gameTitleKey;
   private final Menus menus = Menus.get();
   private String heading = "";
   private @Nullable Language language;
   /** Whether the key that is handled right now is held down, 1.21.1 does not tell screens. */
   public static boolean repeating;

   protected Page(String title, String gameTitle, @Nullable Screen parent) {
      super(Component.translatable(gameTitle));
      this.titleKey = title;
      this.gameTitleKey = gameTitle;
      this.parent = parent;
      this.minecraft = Minecraft.getInstance();
      this.font = this.minecraft.font;
      this.menu = new Menu(this.menus.session(), this.menus.font());
   }

   protected Page(Component title, @Nullable Screen parent) {
      super(title);
      this.titleKey = null;
      this.gameTitleKey = "";
      this.parent = parent;
      this.minecraft = Minecraft.getInstance();
      this.font = this.minecraft.font;
      this.menu = new Menu(this.menus.session(), this.menus.font());
   }

   @Override
   public Component getTitle() {
      return this.titleKey == null ? super.getTitle() : Component.literal(Words.of(this.titleKey, this.gameTitleKey));
   }

   public static @Nullable Page in(@Nullable Screen screen) {
      return screen instanceof Page page ? page : (screen instanceof Wrapped wrapped ? wrapped.page() : null);
   }

   public final Menu menu() {
      return this.menu;
   }

   protected abstract Arrangement content();

   protected List<MenuItem> footer() {
      return List.of(new MenuItem("done", CommonComponents.GUI_DONE.getString(), this::goBack));
   }

   protected abstract Screen vanilla();

   protected boolean hasLogo() {
      return false;
   }

   protected String heading() {
      return Words.large(this.getTitle().getString());
   }

   protected void beforeFrame(double seconds) {
   }

   protected void drawOver(GuiGraphics graphics) {
   }

   protected boolean isBeforeWorld() {
      return true;
   }

   protected void escape(KeyEvent event) {
      if (this.shouldCloseOnEsc()) {
         this.goBack();
      }
   }

   protected boolean otherKey(KeyEvent event) {
      return false;
   }

   protected boolean move(int direction) {
      return false;
   }

   protected void keyChosen(KeyBind bind, Key key) {
   }

   protected final void rebuild() {
      this.language = Language.getInstance();
      this.menu.show(this.content(), this.footer());
   }

   protected final boolean fits(String title) {
      return this.menus.titleWidth(title) <= this.width - 24;
   }

   protected final boolean comesFromGame() {
      return this.isBeforeWorld() && Backdrop.isStarting();
   }

   protected final void open(Screen screen) {
      this.menu.play(Sound.OPEN);
      this.minecraft.setScreen(Swap.fitting(screen));
   }

   protected final void goBack() {
      this.menu.play(Sound.BACK);
      this.onClose();
   }

   @Override
   public void onClose() {
      this.minecraft.setScreen(Swap.fitting(this.parent));
   }

   private void safely(Runnable action) {
      try {
         action.run();
      } catch (RuntimeException | LinkageError e) {
         Fallback.leave(this, e);
      }
   }

   @Override
   public void added() {
      this.safely(() -> {
         this.menus.step();
         this.rebuild();
         this.menu.open(this.comesFromGame() ? 0.16 : 0.0);
      });
   }

   @Override
   public void removed() {
      this.menu.stopListening();
      this.menu.stopEditing();
   }

   @Override
   protected void init() {
      this.repositionElements();
   }

   @Override
   protected void repositionElements() {
      this.safely(() -> {
         if (this.language != null && this.language != Language.getInstance()) {
            this.rebuild();
         }

         this.heading = this.heading();
         this.menu.resize(new Frame(this.width, this.height));
      });
   }

   private double step() {
      return this.menus.step();
   }

   private void background(GuiGraphics graphics, double seconds) {
      if (this.minecraft.level != null && this.isBeforeWorld()) {
         Backdrop.paint(graphics, seconds);
      } else {
         graphics.fill(0, 0, this.width, this.height, BLACK);
      }
   }

   @Override
   public final void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
      try {
         double seconds = this.step();
         this.background(graphics, seconds);
         if (this.menu.isSliding()) {
            this.menu.drag(mouseX, mouseY);
         }

         this.beforeFrame(seconds);
         this.menu.advance(seconds);
         this.menus.paint(graphics, this.menu, this.hasLogo() ? null : this.heading);
         this.drawOver(graphics);
      } catch (RuntimeException | LinkageError e) {
         Fallback.leave(this, e);
      }
   }

   @Override
   public final boolean keyPressed(int key, int scancode, int modifiers) {
      KeyEvent event = new KeyEvent(key, scancode, modifiers, repeating);
      boolean[] used = new boolean[]{true};
      this.safely(() -> used[0] = this.key(event));
      return used[0];
   }

   private boolean key(KeyEvent event) {
      KeyBind listening = this.menu.listening();
      if (listening != null) {
         if (event.repeat()) {
            return true;
         }

         this.menu.stopListening();
         this.keyChosen(listening, InputConstants.getKey(event.input(), event.scancode()));
         return true;
      } else {
         if (event.isUp() || event.isDown()) {
            int direction = event.isUp() ? -1 : 1;
            if (!event.hasShiftDown() || !this.move(direction)) {
               this.menu.arrow(0, direction);
            }
         } else if (event.isCycleFocus()) {
            this.menu.tab(event.hasShiftDown());
         } else if (this.menu.editing() != null) {
            this.typingKey(event);
         } else if (event.isLeft() || event.isRight()) {
            this.menu.arrow(event.isLeft() ? -1 : 1, 0);
         } else if (event.isSelection()) {
            if (!event.repeat()) {
               this.menu.useFocused();
            }
         } else {
            if (!event.isEscape()) {
               return this.otherKey(event);
            }

            if (!event.repeat()) {
               this.escape(event);
            }
         }

         return true;
      }
   }

   private void typingKey(KeyEvent event) {
      TextField field = this.menu.editing();
      if (event.isConfirmation()) {
         this.menu.confirmEditing();
      } else if (event.isEscape()) {
         this.menu.finishEditing();
      } else if (!event.isLeft() && !event.isRight()) {
         if (event.input() == InputConstants.KEY_HOME || event.input() == InputConstants.KEY_END) {
            field.moveCursor(event.input() == InputConstants.KEY_HOME ? -field.text().length() : field.text().length());
            this.menu.refresh();
         } else if (event.input() == InputConstants.KEY_DELETE && field.moveCursor(1)) {
            this.menu.erase(false);
         } else if (event.input() == InputConstants.KEY_BACKSPACE || event.input() == InputConstants.KEY_DELETE) {
            this.menu.erase(event.hasControlDown());
         } else if (event.isPaste()) {
            this.menu.type(this.minecraft.keyboardHandler.getClipboard());
         } else if (event.isCopy() && !field.isEmpty()) {
            this.minecraft.keyboardHandler.setClipboard(field.text());
         }
      } else {
         field.moveCursor(event.isLeft() ? -1 : 1);
         this.menu.refresh();
      }
   }

   @Override
   public final boolean keyReleased(int key, int scancode, int modifiers) {
      this.safely(this.menu::refresh);
      return false;
   }

   @Override
   public final boolean charTyped(char letter, int modifiers) {
      this.safely(() -> this.menu.type(String.valueOf(letter)));
      return true;
   }

   @Override
   public final void mouseMoved(double x, double y) {
      this.safely(() -> this.menu.pointAt(x, y));
   }

   @Override
   public final boolean mouseClicked(double x, double y, int button) {
      this.safely(() -> {
         KeyBind listening = this.menu.listening();
         if (listening != null) {
            this.menu.stopListening();
            this.keyChosen(listening, Type.MOUSE.getOrCreate(button));
         } else if (button == InputConstants.MOUSE_BUTTON_LEFT) {
            this.menu.press(x, y);
         } else if (button == InputConstants.MOUSE_BUTTON_RIGHT) {
            this.menu.clickBackwards(x, y);
         }
      });
      return true;
   }

   @Override
   public final boolean mouseDragged(double x, double y, int button, double dx, double dy) {
      if (button == InputConstants.MOUSE_BUTTON_LEFT) {
         this.safely(() -> this.menu.drag(x, y));
      }

      return true;
   }

   @Override
   public final boolean mouseReleased(double x, double y, int button) {
      if (button == InputConstants.MOUSE_BUTTON_LEFT) {
         this.safely(this.menu::release);
      }

      return true;
   }

   @Override
   public final boolean mouseScrolled(double x, double y, double sideways, double notches) {
      this.safely(() -> this.menu.wheel(notches));
      return true;
   }

   @Override
   protected final void updateNarratedWidget(NarrationElementOutput output) {
      Narration.describe(this.menu, output);
   }
}
