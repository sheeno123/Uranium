package dev.uranium.client.menu.widget;

import net.minecraft.util.Mth;
public enum Sound {
   HOVER("hover"),
   OPEN("open"),
   BACK("back"),
   ON("on"),
   OFF("off"),
   CYCLE("cycle"),
   PRESS("press"),
   LISTEN("listen"),
   ERROR("error"),
   WEAR("wear"),
   SLIDE_0("slide_0"),
   SLIDE_1("slide_1"),
   SLIDE_2("slide_2"),
   SLIDE_3("slide_3"),
   SLIDE_4("slide_4"),
   SLIDE_5("slide_5"),
   SLIDE_6("slide_6"),
   SLIDE_7("slide_7"),
   SLIDE_8("slide_8"),
   SLIDE_9("slide_9"),
   SLIDE_10("slide_10");

   private static final Sound[] ALL = values();
   private static final int SLIDES = 11;
   private final String event;

   Sound(String event) {
      this.event = "ui." + event;
   }

   public String event() {
      return this.event;
   }

   public static Sound slide(double fraction) {
      return ALL[SLIDE_0.ordinal() + (int)Math.round(Mth.clamp(fraction, 0.0, 1.0) * 10.0)];
   }

   public static Sound typed(int length) {
      return ALL[SLIDE_0.ordinal() + length % 11];
   }

   public boolean isQuick() {
      return this == HOVER || this.ordinal() >= SLIDE_0.ordinal();
   }
}
