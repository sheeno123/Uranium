package dev.uranium.client.menu.widget;

import dev.uranium.client.menu.motion.Motion;
import dev.uranium.client.menu.text.Lines;
import dev.uranium.client.menu.text.TextWidth;
import java.util.function.Supplier;
import org.jetbrains.annotations.Nullable;

public abstract sealed class Widget
   permits Choice,
   ConfirmText,
   Cycle,
   Fact,
   FigureView,
   Fold,
   Heading,
   KeyBind,
   Link,
   ListEntry,
   LoadingView,
   MenuItem,
   MessageText,
   PackEntry,
   PlusRow,
   Slider,
   TextField,
   Toggle,
   WardrobeEntry,
   WorldPicture {
   private static final int TEXT_ROW = 9;
   private static final int TEXT_GAP = 8;
   private final String id;
   private final String label;
   private String tip = "";
   private @Nullable Supplier<String> tipSource;
   private @Nullable Supplier<String> lock;
   private String value = "";
   private String shownLabel;
   private String shownValue = "";
   private int shownValueWidth;
   private int fittedTo = -1;
   private int x;
   private int y;
   private int contentY;
   private int width;
   private int height;
   private boolean fixed;
   private boolean staying;
   private int reach = 4;
   private double light;
   private double sinceChange = 9.0;

   protected Widget(String id, String label) {
      this.id = id;
      this.label = label;
      this.shownLabel = label;
   }

   public final String id() {
      return this.id;
   }

   public final String label() {
      return this.label;
   }

   public String tip() {
      return this.tip;
   }

   public final Widget withTip(String tip) {
      this.tip = tip;
      return this;
   }

   public final Widget withTip(Supplier<String> source) {
      this.tipSource = source;
      return this;
   }

   public final void place(int x, int y, int width, int height) {
      this.x = x;
      this.y = y;
      this.contentY = y;
      this.width = width;
      this.height = height;
      this.fixed = false;
   }

   public final void fix(int x, int y, int width, int height) {
      this.place(x, y, width, height);
      this.fixed = true;
   }

   public final void setStaying(boolean staying) {
      this.staying = staying;
   }

   public final boolean isStaying() {
      return this.staying;
   }

   public final void scrollTo(int offset) {
      if (!this.fixed) {
         this.y = this.contentY + offset;
      }
   }

   public final int x() {
      return this.x;
   }

   public final int y() {
      return this.y;
   }

   public final int width() {
      return this.width;
   }

   public final int height() {
      return this.height;
   }

   public final int right() {
      return this.x + this.width;
   }

   public final int bottom() {
      return this.y + this.height;
   }

   public final boolean isFixed() {
      return this.fixed;
   }

   public int rowHeight() {
      return 9;
   }

   public boolean isTall() {
      return false;
   }

   public final void setReach(int reach) {
      this.reach = reach;
   }

   protected int reachSideways() {
      return 8;
   }

   protected int reachUpAndDown() {
      return this.reach;
   }

   public final boolean isHit(double pointerX, double pointerY) {
      int sideways = this.reachSideways();
      int vertical = this.reachUpAndDown();
      return pointerX >= this.x - sideways && pointerX < this.right() + sideways && pointerY >= this.y - vertical && pointerY < this.bottom() + vertical;
   }

   protected String readValue() {
      return "";
   }

   protected int roomBesideValue() {
      return 0;
   }

   public final void refresh(TextWidth font) {
      if (this.tipSource != null) {
         this.tip = this.tipSource.get();
      }

      String now = this.readValue();
      if (this.fittedTo != this.width || !now.equals(this.value)) {
         this.value = now;
         this.fittedTo = this.width;
         this.fit(font);
      }
   }

   protected final void fitAgain() {
      this.fittedTo = -1;
   }

   protected void fit(TextWidth font) {
      int room = this.width - this.roomBesideValue();
      int labelWidth = font.of(this.label);
      int valueWidth = this.value.isEmpty() ? 0 : font.of(this.value) + 8;
      if (labelWidth + valueWidth > room) {
         int half = room / 2;
         int labelRoom = valueWidth <= half ? room - valueWidth : Math.min(labelWidth, half);
         this.setShown(Lines.clip(this.label, labelRoom, font), Lines.clip(this.value, room - Math.min(labelWidth, labelRoom) - 8, font), font);
      } else {
         this.setShown(this.label, this.value, font);
      }
   }

   protected final void setShown(String label, String value, TextWidth font) {
      this.shownLabel = label;
      this.shownValue = value;
      this.shownValueWidth = value.isEmpty() ? 0 : font.of(value);
   }

   public final String value() {
      return this.value;
   }

   public final String shownLabel() {
      return this.shownLabel;
   }

   public final String shownValue() {
      return this.shownValue;
   }

   public final int shownValueWidth() {
      return this.shownValueWidth;
   }

   public final Widget lockedBecause(Supplier<String> why) {
      this.lock = why;
      return this;
   }

   protected final boolean refuses(Host host) {
      String why = this.lock == null ? "" : this.lock.get();
      if (!why.isEmpty()) {
         host.refuse(why);
      }

      return !why.isEmpty();
   }

   public final double light() {
      return this.light;
   }

   public final double sinceChange() {
      return this.sinceChange;
   }

   public final void flash() {
      this.sinceChange = 0.0;
   }

   public final void advance(double seconds, boolean focused, boolean motion) {
      this.light = Motion.stepLight(this.light, focused, seconds, motion);
      this.sinceChange += seconds;
   }

   public void takeOver(Widget earlier) {
      this.light = earlier.light;
      this.sinceChange = earlier.sinceChange;
   }

   public boolean canFocus() {
      return true;
   }

   public int dotTravel() {
      return 22;
   }

   public void use(Host host) {
   }

   public void useBackwards(Host host) {
   }

   public boolean step(Host host, int direction) {
      return false;
   }
}
