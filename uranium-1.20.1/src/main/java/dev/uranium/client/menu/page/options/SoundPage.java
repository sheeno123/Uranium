package dev.uranium.client.menu.page.options;

import dev.uranium.client.menu.page.Words;
import dev.uranium.client.menu.widget.Widget;
import java.util.List;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.SoundOptionsScreen;
import net.minecraft.sounds.SoundSource;
import org.jetbrains.annotations.Nullable;

public final class SoundPage extends SettingsPage {
   private static final String DEFAULT_DEVICE = "";

   public SoundPage(@Nullable Screen parent) {
      super("uranium.sound", "options.sounds.title", parent);
   }

   @Override
   protected Screen vanilla() {
      return new SoundOptionsScreen(this.parent, this.options);
   }

   @Override
   protected void addRows(List<Widget> rows) {
      this.addVolume(rows, "uranium.sound.master", SoundSource.MASTER);
      this.addVolume(rows, "uranium.sound.music", SoundSource.MUSIC);
      this.addVolume(rows, "uranium.sound.jukebox", SoundSource.RECORDS);
      this.addVolume(rows, "uranium.sound.weather", SoundSource.WEATHER);
      this.addVolume(rows, "uranium.sound.blocks", SoundSource.BLOCKS);
      this.addVolume(rows, "uranium.sound.hostile", SoundSource.HOSTILE);
      this.addVolume(rows, "uranium.sound.friendly", SoundSource.NEUTRAL);
      this.addVolume(rows, "uranium.sound.players", SoundSource.PLAYERS);
      this.addVolume(rows, "uranium.sound.ambient", SoundSource.AMBIENT);
      this.addVolume(rows, "uranium.sound.voice", SoundSource.VOICE);
      OptionInstance<String> device = this.options.soundDevice();
      rows.add(
         this.settings
            .cycle(
               "uranium.sound.device",
               device,
               null,
               () -> Settings.valuesOf(device),
               value -> value.equals("") ? Words.of("uranium.sound.device.default", "options.audioDevice.default") : Settings.gameText(device, value)
            )
      );
      rows.add(this.settings.toggle("uranium.sound.directional", this.options.directionalAudio()));
   }

   private void addVolume(List<Widget> rows, String key, SoundSource source) {
      rows.add(this.settings.percent(key, this.options.getSoundSourceOptionInstance(source)));
   }
}
