package dev.uranium.client.menu.page;

import dev.uranium.client.menu.widget.Sound;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;

final class UiSounds implements Consumer<Sound> {
   private final Map<Sound, ResourceLocation> events = new EnumMap<>(Sound.class);

   UiSounds() {
      for (Sound sound : Sound.values()) {
         this.events.put(sound, ResourceLocation.fromNamespaceAndPath("uranium", sound.event()));
      }
   }

   public void accept(Sound sound) {
      if (MenuStyle.isUranium()) {
         Minecraft.getInstance()
            .getSoundManager()
            .play(
               new SimpleSoundInstance(
                  this.events.get(sound), SoundSource.MASTER, 1.0F, 1.0F, SoundInstance.createUnseededRandom(), false, 0, Attenuation.NONE, 0.0, 0.0, 0.0, true
               )
            );
      }
   }
}
