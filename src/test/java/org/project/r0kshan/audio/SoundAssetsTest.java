package org.project.r0kshan.audio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.jme3.asset.AssetManager;
import com.jme3.audio.AudioBuffer;
import com.jme3.audio.AudioKey;
import org.junit.jupiter.api.Test;
import org.project.r0kshan.TestAssets;

/** Every sound file loads, in the format the generator writes; the chiptune is a whole loop. */
public class SoundAssetsTest {
  private static final int SAMPLE_RATE = 22050;
  private static final int CHIPTUNE_BARS = 8;
  private static final int CHIPTUNE_BPM = 100;
  private static final int BEATS_PER_BAR = 4;
  private static final float SECONDS_PER_MINUTE = 60f;
  private static final short LOOP_SEAM = 600;

  private final AssetManager assets = TestAssets.create();

  private AudioBuffer load(final String path) {
    return (AudioBuffer) assets.loadAudio(new AudioKey(path));
  }

  private AudioBuffer chiptune() {
    return load(Music.MENU.getAssetPath());
  }

  @Test
  public void testEveryTrackAndEffectIsMono16BitAt22kHz() {
    for (final String path : new String[] {
        Music.MENU.getAssetPath(), Music.GAME.getAssetPath(), Sound.CLICK.getAssetPath(),
        Sound.JUMP.getAssetPath(), Sound.PICKUP.getAssetPath()}) {
      final AudioBuffer audio = load(path);
      assertEquals("22050 Hz, 1 channel, 16 bits", audio.getSampleRate() + " Hz, "
          + audio.getChannels() + " channel, " + audio.getBitsPerSample() + " bits", path);
    }
  }

  @Test
  public void testChiptuneLastsExactlyEightBars() {
    final float bars = CHIPTUNE_BARS * BEATS_PER_BAR * SECONDS_PER_MINUTE / CHIPTUNE_BPM;
    assertEquals(bars, chiptune().getDuration(), 1f / SAMPLE_RATE * 2);
  }

  @Test
  public void testChiptuneIsNotSilent() {
    final short[] samples = samples(chiptune());
    short loudest = 0;
    for (final short sample : samples) {
      loudest = (short) Math.max(loudest, Math.abs(sample));
    }
    assertTrue(loudest > Short.MAX_VALUE / 2);
  }

  @Test
  public void testChiptuneLoopsWithoutAClick() {
    final short[] samples = samples(chiptune());
    assertTrue(Math.abs(samples[0] - samples[samples.length - 1]) < LOOP_SEAM);
  }

  private static short[] samples(final AudioBuffer audio) {
    final short[] samples = new short[audio.getData().limit() / 2];
    audio.getData().rewind();
    audio.getData().asShortBuffer().get(samples);
    return samples;
  }
}
