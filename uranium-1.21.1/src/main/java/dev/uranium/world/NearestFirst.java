package dev.uranium.world;

import java.util.List;
import net.minecraft.world.entity.Entity;

public final class NearestFirst {
   private static final int SMALL = 24;

   private NearestFirst() {
   }

   public static <T extends Entity> void sort(List<T> list, Entity from) {
      int count = list.size();
      if (count >= 2) {
         Object[] entities = list.toArray();
         double[] distances = new double[count];

         for (int i = 0; i < count; i++) {
            distances[i] = from.distanceToSqr((Entity)entities[i]);
         }

         sort(entities, distances);

         for (int i = 0; i < count; i++) {
            list.set(i, (T)entities[i]);
         }
      }
   }

   static void sort(Object[] entries, double[] keys) {
      int count = entries.length;

      for (int from = 0; from < count; from += 24) {
         insert(entries, keys, from, Math.min(from + 24, count));
      }

      if (count > 24) {
         Object[] entriesFrom = entries;
         double[] keysFrom = keys;
         Object[] entriesTo = new Object[count];
         double[] keysTo = new double[count];

         for (int size = 24; size < count; size *= 2) {
            for (int from = 0; from < count; from += size * 2) {
               merge(entriesFrom, keysFrom, from, Math.min(from + size, count), Math.min(from + size * 2, count), entriesTo, keysTo);
            }

            Object[] entriesSwap = entriesFrom;
            double[] keysSwap = keysFrom;
            entriesFrom = entriesTo;
            keysFrom = keysTo;
            entriesTo = entriesSwap;
            keysTo = keysSwap;
         }

         if (entriesFrom != entries) {
            System.arraycopy(entriesFrom, 0, entries, 0, count);
            System.arraycopy(keysFrom, 0, keys, 0, count);
         }
      }
   }

   private static void insert(Object[] entries, double[] keys, int from, int to) {
      for (int i = from + 1; i < to; i++) {
         Object entry = entries[i];
         double key = keys[i];

         int place;
         for (place = i; place > from && Double.compare(keys[place - 1], key) > 0; place--) {
            entries[place] = entries[place - 1];
            keys[place] = keys[place - 1];
         }

         entries[place] = entry;
         keys[place] = key;
      }
   }

   private static void merge(Object[] entries, double[] keys, int from, int middle, int to, Object[] entriesTo, double[] keysTo) {
      int left = from;
      int right = middle;

      for (int i = from; i < to; i++) {
         int next = right >= to || left < middle && Double.compare(keys[left], keys[right]) <= 0 ? left++ : right++;
         entriesTo[i] = entries[next];
         keysTo[i] = keys[next];
      }
   }
}
