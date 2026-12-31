package dev.uranium.client.menu.state;

import dev.uranium.client.menu.motion.Sparks;
import dev.uranium.client.menu.widget.Sound;
import java.util.Random;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

public final class Session {
   private static final double QUICK_SOUND_GAP = 0.032;
   private final Consumer<Sound> speaker;
   private final BooleanSupplier motion;
   private final Sparks sparks = new Sparks(new Random());
   private double time;
   private double lastQuickSound = -1.0;

   public Session(Consumer<Sound> speaker, BooleanSupplier motion) {
      this.speaker = speaker;
      this.motion = motion;
   }

   public boolean hasMotion() {
      return this.motion.getAsBoolean();
   }

   public Sparks sparks() {
      return this.sparks;
   }

   public double time() {
      return this.time;
   }

   public void setTime(double time) {
      this.time = time;
   }

   void advance(double seconds) {
      this.time += seconds;
      if (this.hasMotion()) {
         this.sparks.advance(seconds);
      } else {
         this.sparks.clear();
      }
   }

   void burst(double x, double y, int sparks) {
      if (this.hasMotion()) {
         this.sparks.burst(x, y, sparks);
      }
   }

   public void play(Sound sound) {
      if (sound.isQuick()) {
         if (this.time - this.lastQuickSound < 0.032) {
            return;
         }

         this.lastQuickSound = this.time;
      }

      this.speaker.accept(sound);
   }
}
