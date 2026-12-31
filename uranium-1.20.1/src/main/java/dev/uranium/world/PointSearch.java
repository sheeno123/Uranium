package dev.uranium.world;

import java.util.Collections;
import java.util.Iterator;
import java.util.Set;
import java.util.Map.Entry;
import java.util.Spliterators.AbstractSpliterator;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.SectionPos;
import net.minecraft.world.entity.ai.village.poi.PoiRecord;
import net.minecraft.world.entity.ai.village.poi.PoiSection;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.ai.village.poi.PoiManager.Occupancy;

public final class PointSearch extends AbstractSpliterator<PoiRecord> {
   private final SectionColumns storage;
   private final Predicate<Holder<PoiType>> type;
   private final Predicate<? super PoiRecord> occupancy;
   private final int centerX;
   private final int centerZ;
   private final int radius;
   private final int firstChunkX;
   private final int lastChunkX;
   private final int lastChunkZ;
   private int chunkX;
   private int chunkZ;
   private Object[] sections = new Object[0];
   private int section;
   private Iterator<Entry<Holder<PoiType>, Set<PoiRecord>>> types = Collections.emptyIterator();
   private Iterator<PoiRecord> records = Collections.emptyIterator();

   public PointSearch(SectionColumns storage, Predicate<Holder<PoiType>> type, BlockPos center, int radius, Occupancy occupancy) {
      super(Long.MAX_VALUE, 272);
      this.storage = storage;
      this.type = type;
      this.occupancy = occupancy.getTest();
      this.centerX = center.getX();
      this.centerZ = center.getZ();
      this.radius = radius;
      int chunks = Math.floorDiv(radius, 16) + 1;
      this.firstChunkX = SectionPos.blockToSectionCoord(this.centerX) - chunks;
      this.lastChunkX = this.firstChunkX + 2 * chunks;
      this.chunkX = this.firstChunkX;
      this.chunkZ = SectionPos.blockToSectionCoord(this.centerZ) - chunks;
      this.lastChunkZ = this.chunkZ + 2 * chunks;
   }

   @Override
   public boolean tryAdvance(Consumer<? super PoiRecord> action) {
      while (true) {
         if (this.records.hasNext()) {
            PoiRecord record = this.records.next();
            if (this.occupancy.test(record) && this.inReach(record.getPos())) {
               action.accept(record);
               return true;
            }
         } else if (this.types.hasNext()) {
            Entry<Holder<PoiType>, Set<PoiRecord>> entry = this.types.next();
            if (this.type.test(entry.getKey())) {
               this.records = entry.getValue().iterator();
            }
         } else if (this.section < this.sections.length) {
            this.types = ((PoiSection)this.sections[this.section++]).byType.entrySet().iterator();
         } else {
            if (this.chunkZ > this.lastChunkZ) {
               return false;
            }

            this.sections = this.storage.uranium$sectionsIn(this.chunkX, this.chunkZ);
            this.section = 0;
            if (++this.chunkX > this.lastChunkX) {
               this.chunkX = this.firstChunkX;
               this.chunkZ++;
            }
         }
      }
   }

   private boolean inReach(BlockPos pos) {
      return Math.abs(pos.getX() - this.centerX) <= this.radius && Math.abs(pos.getZ() - this.centerZ) <= this.radius;
   }
}
