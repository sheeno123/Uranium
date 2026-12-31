package dev.uranium.client.menu.page;

import net.minecraft.client.gui.screens.Screen;
import org.jetbrains.annotations.Nullable;

public interface Replaceable {
   @Nullable Screen uranium$page();

   void uranium$setPage(Screen var1);

   boolean uranium$isWanted();

   void uranium$want();
}
