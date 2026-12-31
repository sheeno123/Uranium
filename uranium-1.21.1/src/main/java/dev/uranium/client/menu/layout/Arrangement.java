package dev.uranium.client.menu.layout;

import dev.uranium.client.menu.text.TextWidth;
import dev.uranium.client.menu.widget.Widget;
import java.util.List;

public interface Arrangement {
   List<Widget> widgets();

   int arrange(Frame var1, TextWidth var2);
}
