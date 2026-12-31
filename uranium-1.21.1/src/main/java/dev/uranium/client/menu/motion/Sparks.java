package dev.uranium.client.menu.motion;

import java.util.Random;

public final class Sparks {
   public static final double LIFE = 0.7;
   private static final int MOST = 256;
   private final double[] x = new double[256];
   private final double[] y = new double[256];
   private final double[] angle = new double[256];
   private final double[] speed = new double[256];
   private final double[] age = new double[256];
   private final Random random;
   private int count;

   public Sparks(Random random) {
      this.random = random;
   }

   public void burst(double x, double y, int sparks) {
      for (int i = 0; i < sparks && this.count < 256; i++) {
         this.x[this.count] = x;
         this.y[this.count] = y;
         this.angle[this.count] = this.random.nextDouble() * 6.28;
         this.speed[this.count] = 12.0 + this.random.nextDouble() * 26.0;
         this.age[this.count] = 0.0;
         this.count++;
      }
   }

   public void advance(double seconds) {
      int kept = 0;

      for (int i = 0; i < this.count; i++) {
         double older = this.age[i] + seconds;
         if (older < 0.7) {
            this.x[kept] = this.x[i];
            this.y[kept] = this.y[i];
            this.angle[kept] = this.angle[i];
            this.speed[kept] = this.speed[i];
            this.age[kept] = older;
            kept++;
         }
      }

      this.count = kept;
   }

   public void clear() {
      this.count = 0;
   }

   public int count() {
      return this.count;
   }

   private double flown(int i) {
      return this.speed[i] * (1.0 - Math.exp(-this.age[i] * 6.0));
   }

   public double x(int i) {
      return this.x[i] + Math.cos(this.angle[i]) * this.flown(i) - 1.0;
   }

   public double y(int i) {
      return this.y[i] + Math.sin(this.angle[i]) * this.flown(i) - 1.0;
   }

   public int size(int i) {
      return this.age[i] < 0.2 ? 2 : 1;
   }

   public boolean isWhite(int i) {
      return this.age[i] < 0.15;
   }

   public double alpha(int i) {
      return 1.0 - this.age[i] / 0.7;
   }
}
