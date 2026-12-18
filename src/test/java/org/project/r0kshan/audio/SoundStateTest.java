package org.project.r0kshan.audio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.jme3.system.AppSettings;
import java.util.Arrays;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.project.r0kshan.Headless;
import org.project.r0kshan.settings.Setting;

/** The audio settings reach the listener, every track and every effect; tracks switch on demand. */
public class SoundStateTest {
  private final AppSettings settings = Setting.defaults();
  private Headless<Headless.EmptyApp> game;
  private Headless.EmptyApp app;
  private SoundState sounds;

  @BeforeEach
  protected void setUp() {
    game = Headless.launch();
    app = game.app();
    sounds = new SoundState(settings);
    game.run(() -> app.getStateManager().attach(sounds));
    game.frames(2);
  }

  @AfterEach
  protected void tearDown() {
    game.close();
  }

  private void choose(final Setting setting, final int choice) {
    game.run(() -> setting.select(settings, choice));
    game.frames(2);
  }

  @Test
  public void testMasterVolumeSetsTheListener() {
    choose(Setting.MASTER_VOLUME, 5);
    assertEquals(0.5f, game.call(() -> app.getListener().getVolume()), 1e-6f);
  }

  @Test
  public void testMusicVolumeSetsEveryTrack() {
    choose(Setting.MUSIC_VOLUME, 3);
    for (final Music music : Music.values()) {
      assertEquals(0.3f, game.call(() -> sounds.getMusic(music).getVolume()),
          1e-6f, music.name());
    }
  }

  @Test
  public void testEffectsVolumeSetsEveryEffect() {
    choose(Setting.EFFECTS_VOLUME, 7);
    for (final Sound sound : Sound.values()) {
      assertEquals(0.7f, game.call(() -> sounds.getEffect(sound).getVolume()),
          1e-6f, sound.name());
    }
  }

  @Test
  public void testZeroMutes() {
    choose(Setting.MASTER_VOLUME, 0);
    assertEquals(0f, game.call(() -> app.getListener().getVolume()), 0f);
  }

  @Test
  public void testEveryTrackLoops() {
    assertTrue(game.call(() -> Arrays.stream(Music.values())
        .allMatch(music -> sounds.getMusic(music).isLooping())));
  }

  @Test
  public void testTheChiptuneIsTheMenuTrack() {
    final float eightBarsAt100Bpm = 8 * 4 * 60f / 100;
    assertEquals(eightBarsAt100Bpm,
        game.call(() -> sounds.getMusic(Music.MENU).getAudioData().getDuration()), 1e-3f);
  }

  @Test
  public void testTheMenuTrackPlaysFirst() {
    assertEquals(Music.MENU, game.call(sounds::getTrack));
  }

  @Test
  public void testSwitchingTracks() {
    game.run(() -> sounds.playMusic(Music.GAME));
    assertEquals(Music.GAME, game.call(sounds::getTrack));
  }

  @Test
  public void testSwitchingBackToTheMenuTrack() {
    game.run(() -> sounds.playMusic(Music.GAME));
    game.run(() -> sounds.playMusic(Music.MENU));
    assertEquals(Music.MENU, game.call(sounds::getTrack));
  }

  @Test
  public void testPlayingWithoutASoundCardIsSilent() {
    game.run(() -> sounds.play(Sound.PICKUP));
    assertTrue(game.call(sounds::isEnabled));
  }
}
