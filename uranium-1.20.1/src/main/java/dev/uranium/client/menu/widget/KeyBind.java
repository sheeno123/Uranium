package dev.uranium.client.menu.widget;

public final class KeyBind extends Widget {
   private static final String LISTENING = "> ? <";
   private final KeyBind.Setting setting;
   private final String wayOut;
   private boolean listening;

   public KeyBind(String id, String label, KeyBind.Setting setting, String wayOut) {
      super(id, label);
      this.setting = setting;
      this.wayOut = wayOut;
   }

   @Override
   public String tip() {
      return this.listening ? this.wayOut : super.tip();
   }

   public KeyBind.Setting setting() {
      return this.setting;
   }

   public boolean isListening() {
      return this.listening;
   }

   public boolean hasConflict() {
      return this.setting.hasConflict();
   }

   public void setListening(boolean listening) {
      this.listening = listening;
   }

   @Override
   protected String readValue() {
      return this.listening ? "> ? <" : (this.setting.hasConflict() ? "! " + this.setting.text() + " !" : this.setting.text());
   }

   @Override
   public void use(Host host) {
      host.listen(this);
   }

   public interface Setting {
      String text();

      boolean hasConflict();
   }
}
