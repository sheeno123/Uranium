package dev.uranium.client.menu.widget;

public interface Host {
   void play(Sound var1);

   void changed(Widget var1, Sound var2);

   void burst(double var1, double var3, int var5);

   void notice(String var1);

   void clearNotice();

   void refuse(String var1);

   void listen(KeyBind var1);

   void edit(TextField var1);
}
