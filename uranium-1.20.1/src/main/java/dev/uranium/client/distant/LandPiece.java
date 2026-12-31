package dev.uranium.client.distant;

import dev.uranium.distant.LandQuads;
import dev.uranium.distant.LandView;

/** The land of one tile, drawn together with others as a {@link LandPatch}. */
final class LandPiece {
   /** Some of the chunks there are real. */
   static final int WITH_HOLE = 1;
   static final int WHOLE = 2;
   static final int DRAWN = WITH_HOLE | WHOLE;
   final long key;
   final int x;
   final int z;
   final LandQuads quads;
   final long version;
   int used;
   /** In this frame, and how. 0 when it is not. */
   int drawn;
   boolean hidden;
   /** The frame that {@link HiddenLand} had this answer for. */
   int checkedAt;

   LandPiece(long key, LandQuads quads, long version) {
      int size = 32 << LandView.level(key);
      this.key = key;
      this.x = LandView.tileX(key) * size;
      this.z = LandView.tileZ(key) * size;
      this.quads = quads;
      this.version = version;
   }
}