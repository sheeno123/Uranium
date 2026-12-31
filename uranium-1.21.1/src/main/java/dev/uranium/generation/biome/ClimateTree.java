package dev.uranium.generation.biome;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.world.level.biome.Climate.Parameter;
import net.minecraft.world.level.biome.Climate.RTree;
import net.minecraft.world.level.biome.Climate.TargetPoint;
import net.minecraft.world.level.biome.Climate.RTree.Leaf;
import net.minecraft.world.level.biome.Climate.RTree.Node;
import net.minecraft.world.level.biome.Climate.RTree.SubTree;

public final class ClimateTree<T> {
   private static final int AXES = 7;
   static final int STRIDE = 16;
   private static final long HIGHEST = 16777216L;
   private static final int SEARCHES = 128;
   private final int[] limits;
   private final int[] firstChild;
   private final int[] children;
   private final Object[] values;
   private final ClimateCells cells;
   private final ClimateTree.Search[] searches = new ClimateTree.Search[128];
   private final ThreadLocal<ClimateTree.Search> kept = ThreadLocal.withInitial(ClimateTree.Search::new);

   private ClimateTree(List<Node<T>> nodes) {
      int count = nodes.size();
      this.limits = new int[count * 16];
      this.firstChild = new int[count];
      this.children = new int[count];
      this.values = new Object[count];
      int next = 1;

      for (int i = 0; i < count; i++) {
         Node<T> node = nodes.get(i);

         for (int axis = 0; axis < 7; axis++) {
            this.limits[i * 16 + axis * 2] = (int)node.parameterSpace[axis].min();
            // Minecraft 1.21.1 counts the highest value as inside, the search here stops before it
            this.limits[i * 16 + axis * 2 + 1] = (int)node.parameterSpace[axis].max() + 1;
         }

         if (node instanceof SubTree<T> branch) {
            this.firstChild[i] = next;
            this.children[i] = branch.children.length;
            next += branch.children.length;
         } else {
            this.values[i] = ((Leaf)node).value;
         }
      }

      this.cells = ClimateCells.of(this.limits, IntStream.range(0, count).filter(ix -> this.children[ix] == 0).toArray());
   }

   public static <T> ClimateTree<T> of(RTree<T> tree) {
      List<Node<T>> nodes = new ArrayList<>();
      nodes.add(tree.root);

      for (int i = 0; i < nodes.size(); i++) {
         Node<T> node = nodes.get(i);
         if (node.parameterSpace.length != 7) {
            return null;
         }

         for (Parameter limits : node.parameterSpace) {
            if (isTooLarge(limits.min()) || isTooLarge(limits.max()) || limits.min() > limits.max()) {
               return null;
            }
         }

         if (node instanceof SubTree<T> branch) {
            if (branch.children.length == 0) {
               return null;
            }

            nodes.addAll(List.of(branch.children));
         } else if (!(node instanceof Leaf)) {
            return null;
         }
      }

      return new ClimateTree<>(nodes);
   }

   private static boolean isTooLarge(long value) {
      return value > 16777216L || value < -16777216L;
   }

   public static boolean canFind(TargetPoint target) {
      return !isTooLarge(target.temperature())
         && !isTooLarge(target.humidity())
         && !isTooLarge(target.continentalness())
         && !isTooLarge(target.erosion())
         && !isTooLarge(target.depth())
         && !isTooLarge(target.weirdness());
   }

   private ClimateTree.Search search() {
      long thread = Thread.currentThread().getId();
      int place = (int)thread & 127;
      ClimateTree.Search search = this.searches[place];
      if (search == null || search.thread != thread) {
         this.searches[place] = search = this.kept.get();
      }

      return search;
   }

   public T find(TargetPoint target) {
      ClimateTree.Search search = this.search();
      search.temperature = (int)target.temperature();
      search.humidity = (int)target.humidity();
      search.continentalness = (int)target.continentalness();
      search.erosion = (int)target.erosion();
      search.depth = (int)target.depth();
      search.weirdness = (int)target.weirdness();
      int known = this.cells == null ? -1 : this.findInCell(search);
      if (known >= 0) {
         search.leaf = known;
         return (T)this.values[known];
      }

      search.best = Long.MAX_VALUE;
      if (search.leaf >= 0) {
         search.best = this.distance(search.leaf, search);
      }

      if (this.children[0] == 0) {
         search.leaf = 0;
      } else {
         this.visit(0, search);
      }

      return (T)this.values[search.leaf];
   }

   private int findInCell(ClimateTree.Search search) {
      ClimateCells.Cell cell = search.cell;
      if (cell == null || !cell.has(search.temperature, search.humidity, search.continentalness, search.erosion, search.weirdness)) {
         cell = this.cells.find(search.temperature, search.humidity, search.continentalness, search.erosion, search.weirdness);
         search.cell = cell;
      }

      int found = -1;
      search.best = Long.MAX_VALUE;

      for (int leaf : cell.leaves()) {
         long distance = this.distance(leaf, search);
         if (distance < search.best) {
            search.best = distance;
            found = leaf;
         } else if (distance == search.best) {
            return -1;
         }
      }

      return found;
   }

   private void visit(int node, ClimateTree.Search search) {
      int from = this.firstChild[node];
      int to = from + this.children[node];

      for (int child = from; child < to; child++) {
         long distance = this.distance(child, search);
         if (distance < search.best) {
            if (this.children[child] == 0) {
               search.best = distance;
               search.leaf = child;
            } else {
               this.visit(child, search);
            }
         }
      }
   }

   private long distance(int node, ClimateTree.Search search) {
      int[] limits = this.limits;
      int at = node * 16;
      long distance = square(limits[at + 4], limits[at + 5], search.continentalness) + square(limits[at + 6], limits[at + 7], search.erosion);
      if (distance >= search.best) {
         return distance;
      }

      distance += square(limits[at], limits[at + 1], search.temperature) + square(limits[at + 10], limits[at + 11], search.weirdness);
      return distance >= search.best
         ? distance
         : distance
            + square(limits[at + 2], limits[at + 3], search.humidity)
            + square(limits[at + 8], limits[at + 9], search.depth)
            + square(limits[at + 12], limits[at + 13], 0);
   }

   static long square(int min, int max, int value) {
      long distance = Math.max(Math.max(value - max + 1, min - value), 0);
      return distance * distance;
   }

   private static final class Search {
      private final long thread = Thread.currentThread().getId();
      private int temperature;
      private int humidity;
      private int continentalness;
      private int erosion;
      private int depth;
      private int weirdness;
      private int leaf = -1;
      private long best;
      private ClimateCells.Cell cell;
   }
}
