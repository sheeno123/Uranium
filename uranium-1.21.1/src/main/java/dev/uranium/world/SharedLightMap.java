package dev.uranium.world;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongSet;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap.FastEntrySet;
import it.unimi.dsi.fastutil.objects.ObjectCollection;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.chunk.DataLayer;

public final class SharedLightMap extends Long2ObjectOpenHashMap<DataLayer> {
   private static final long HEIGHT_BITS = SectionPos.asLong(0, -1, 0);
   private static final int FIRST_HEIGHT = 26;
   private static final long[] NONE = new long[0];
   private long[] columns;
   private DataLayer[][] layers;
   private long[] own;
   private boolean columnsShared;
   private boolean layersShared;
   private int shift = 58;
   private int columnCount;
   private int size;
   private int lowest = -5;
   private int height = 26;

   public SharedLightMap() {
      super(0);
      this.columns = new long[64];
      this.layers = new DataLayer[64][];
      this.own = new long[1];
   }

   private SharedLightMap(SharedLightMap from) {
      super(0);
      this.columns = from.columns;
      this.layers = from.layers;
      this.own = NONE;
      this.shift = from.shift;
      this.columnCount = from.columnCount;
      this.size = from.size;
      this.lowest = from.lowest;
      this.height = from.height;
      this.columnsShared = true;
      this.layersShared = true;
   }

   private int home(long column) {
      return (int)(column * -7046029254386353131L >>> this.shift);
   }

   private int find(long column) {
      long[] columns = this.columns;
      int mask = columns.length - 1;
      int place = this.home(column);

      while (columns[place] != column && columns[place] != 0L) {
         place = place + 1 & mask;
      }

      return place;
   }

   public DataLayer get(long section) {
      DataLayer[] column = this.layers[this.find(section | HEIGHT_BITS)];
      int y = SectionPos.y(section) - this.lowest;
      return column != null && y >= 0 && y < column.length ? column[y] : null;
   }

   public boolean containsKey(long section) {
      return this.get(section) != null;
   }

   public DataLayer put(long section, DataLayer layer) {
      int y = SectionPos.y(section);
      if (y < this.lowest || y >= this.lowest + this.height) {
         this.stretch(y);
      }

      this.stopSharing();
      long key = section | HEIGHT_BITS;
      int place = this.find(key);
      if (this.columns[place] == 0L) {
         this.stopSharingColumns();
         if (++this.columnCount > this.columns.length / 8 * 5) {
            this.grow();
            place = this.find(key);
         }

         this.columns[place] = key;
         this.layers[place] = new DataLayer[this.height];
         this.setOwn(place, true);
      }

      DataLayer[] column = this.toChange(place);
      DataLayer before = column[y - this.lowest];
      column[y - this.lowest] = layer;
      this.size += before == null ? 1 : 0;
      return before;
   }

   public DataLayer remove(long section) {
      DataLayer before = this.get(section);
      if (before != null) {
         this.stopSharing();
         int place = this.find(section | HEIGHT_BITS);
         DataLayer[] column = this.toChange(place);
         column[SectionPos.y(section) - this.lowest] = null;
         this.size--;
         if (isEmpty(column)) {
            this.free(place);
         }
      }

      return before;
   }

   private static boolean isEmpty(DataLayer[] column) {
      for (DataLayer layer : column) {
         if (layer != null) {
            return false;
         }
      }

      return true;
   }

   public SharedLightMap clone() {
      this.columnsShared = true;
      this.layersShared = true;
      return new SharedLightMap(this);
   }

   private void stopSharing() {
      if (this.layersShared) {
         this.layers = (DataLayer[][])this.layers.clone();
         this.own = new long[this.layers.length / 64];
         this.layersShared = false;
      }
   }

   private void stopSharingColumns() {
      if (this.columnsShared) {
         this.columns = (long[])this.columns.clone();
         this.columnsShared = false;
      }
   }

   private DataLayer[] toChange(int place) {
      if ((this.own[place >> 6] & 1L << place) == 0L) {
         this.layers[place] = (DataLayer[])this.layers[place].clone();
         this.setOwn(place, true);
      }

      return this.layers[place];
   }

   private void setOwn(int place, boolean own) {
      if (own) {
         this.own[place >> 6] = this.own[place >> 6] | 1L << place;
      } else {
         this.own[place >> 6] = this.own[place >> 6] & ~(1L << place);
      }
   }

   private void grow() {
      long[] columns = this.columns;
      DataLayer[][] layers = this.layers;
      long[] own = this.own;
      this.columns = new long[columns.length * 2];
      this.shift--;
      this.layers = new DataLayer[columns.length * 2][];
      this.own = new long[this.columns.length / 64];

      for (int i = 0; i < columns.length; i++) {
         if (columns[i] != 0L) {
            int place = this.find(columns[i]);
            this.columns[place] = columns[i];
            this.layers[place] = layers[i];
            this.setOwn(place, (own[i >> 6] & 1L << i) != 0L);
         }
      }
   }

   private void free(int hole) {
      this.stopSharingColumns();
      int mask = this.columns.length - 1;

      for (int i = hole + 1 & mask; this.columns[i] != 0L; i = i + 1 & mask) {
         int home = this.home(this.columns[i]);
         if ((i - home & mask) >= (i - hole & mask)) {
            this.columns[hole] = this.columns[i];
            this.layers[hole] = this.layers[i];
            this.setOwn(hole, (this.own[i >> 6] & 1L << i) != 0L);
            hole = i;
         }
      }

      this.columns[hole] = 0L;
      this.layers[hole] = null;
      this.setOwn(hole, false);
      this.columnCount--;
   }

   private void stretch(int y) {
      this.stopSharing();
      int lowest = y < this.lowest ? y - 8 : this.lowest;
      int height = Math.max(this.lowest + this.height, y + 8) - lowest;

      for (int i = 0; i < this.layers.length; i++) {
         if (this.layers[i] != null) {
            DataLayer[] longer = new DataLayer[height];
            System.arraycopy(this.layers[i], 0, longer, this.lowest - lowest, this.height);
            this.layers[i] = longer;
            this.setOwn(i, true);
         }
      }

      this.lowest = lowest;
      this.height = height;
   }

   public void clear() {
      this.columns = new long[64];
      this.layers = new DataLayer[64][];
      this.own = new long[1];
      this.columnsShared = false;
      this.layersShared = false;
      this.shift = 58;
      this.columnCount = 0;
      this.size = 0;
   }

   public int size() {
      return this.size;
   }

   public boolean isEmpty() {
      return this.size == 0;
   }

   private Long2ObjectOpenHashMap<DataLayer> all() {
      Long2ObjectOpenHashMap<DataLayer> all = new Long2ObjectOpenHashMap();

      for (int i = 0; i < this.columns.length; i++) {
         DataLayer[] column = this.layers[i];

         for (int y = 0; column != null && y < column.length; y++) {
            if (column[y] != null) {
               all.put(SectionPos.asLong(SectionPos.x(this.columns[i]), this.lowest + y, SectionPos.z(this.columns[i])), column[y]);
            }
         }
      }

      return all;
   }

   public FastEntrySet<DataLayer> long2ObjectEntrySet() {
      return this.all().long2ObjectEntrySet();
   }

   public LongSet keySet() {
      return this.all().keySet();
   }

   public ObjectCollection<DataLayer> values() {
      return this.all().values();
   }
}
