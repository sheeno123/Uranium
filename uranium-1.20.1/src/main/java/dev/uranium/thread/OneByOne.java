package dev.uranium.thread;

import java.util.ArrayDeque;
import java.util.concurrent.Executor;

/** Passes work on, but never starts one thing inside another. Work that adds work would else go deeper and deeper until there is no room left. */
public final class OneByOne implements Executor {
   private final Executor to;
   private final ThreadLocal<ArrayDeque<Runnable>> waiting = new ThreadLocal<>();

   public OneByOne(Executor to) {
      this.to = to;
   }

   @Override
   public void execute(Runnable work) {
      ArrayDeque<Runnable> outer = this.waiting.get();
      if (outer != null) {
         outer.add(work);
         return;
      }

      ArrayDeque<Runnable> next = new ArrayDeque<>(1);
      this.waiting.set(next);
      Throwable failed = null;

      try {
         for (Runnable now = work; now != null; now = next.poll()) {
            try {
               this.to.execute(now);
            } catch (RuntimeException | Error e) {
               // the others still have to run, or something would never be saved
               if (failed == null) {
                  failed = e;
               } else if (failed != e) {
                  failed.addSuppressed(e);
               }
            }
         }
      } finally {
         this.waiting.remove();
      }

      if (failed instanceof RuntimeException e) {
         throw e;
      } else if (failed != null) {
         throw (Error)failed;
      }
   }
}
