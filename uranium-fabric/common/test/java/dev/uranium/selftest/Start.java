package dev.uranium.selftest;

public final class Start implements net.fabricmc.api.ClientModInitializer {
   @Override
   public void onInitializeClient() {
      new SelfTest();
   }
}
