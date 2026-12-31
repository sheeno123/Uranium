package dev.uranium.distant;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** The ground of the pieces made lately. A tree beside the border has to stand equally high in both. */
final class Neighbors {
   private static final int MOST = 512;
   private final Map<Place, Land> known = new LinkedHashMap<>(16, 0.75F, true) {
      @Override
      protected boolean removeEldestEntry(Map.Entry<Place, Land> eldest) {
         return this.size() > MOST;
      }
   };

   /** Three rows of three, with nothing where the ground is not known. */
   Land[] around(LandTile tile) {
      int wide = tile.step * LandTile.SIZE;
      Land[] around = new Land[9];

      synchronized (this.known) {
         for (int i = 0; i < around.length; i++) {
            around[i] = this.known.get(new Place(tile.level, tile.x / wide + i / 3 - 1, tile.z / wide + i % 3 - 1));
         }

         around[4] = new Land(tile.ground.clone(), tile.water.clone(), tile.top.clone(), tile.biome.clone());
         this.known.put(new Place(tile.level, tile.x / wide, tile.z / wide), around[4]);
      }

      return around;
   }

   record Land(short[] ground, short[] water, BlockState[] top, Holder<Biome>[] biome) {
   }

   private record Place(int level, int x, int z) {
   }
}
