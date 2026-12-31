package dev.uranium.client.particle;

import java.util.Arrays;

/** The light of each block a particle was drawn in during this frame. Only used on the render thread. */
public final class ParticleLight {
   public static final int UNKNOWN = Integer.MIN_VALUE;
   private static final int SIZE = 4096;
   private static final long[] KEYS = new long[SIZE];
   private static final int[] VALUES = new int[SIZE];
   private static final int[] FRAMES = new int[SIZE];
   private static int frame;
   private static Thread collecting;

   private ParticleLight() {
   }

   public static void begin() {
      if (++frame == 0) {
         Arrays.fill(FRAMES, 0);
         frame = 1;
      }

      collecting = Thread.currentThread();
   }

   public static void end() {
      collecting = null;
   }

   public static boolean isActive() {
      return collecting == Thread.currentThread();
   }

   private static int slot(long key) {
      return (int)(key * -7046029254386353131L >>> 52);
   }

   public static int get(long key) {
      int slot = slot(key);
      return FRAMES[slot] == frame && KEYS[slot] == key ? VALUES[slot] : UNKNOWN;
   }

   public static void put(long key, int value) {
      int slot = slot(key);
      KEYS[slot] = key;
      VALUES[slot] = value;
      FRAMES[slot] = frame;
   }
}
