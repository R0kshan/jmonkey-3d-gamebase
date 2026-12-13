package org.project.r0kshan.audio;

import com.jme3.system.AppSettings;
import java.util.List;
import junit.framework.TestCase;
import org.project.r0kshan.Headless;
import org.project.r0kshan.settings.Setting;

/** The audio settings reach the listener, every track and every effect; tracks switch on demand. */
public class SoundStateTest extends TestCase {
  private final AppSettings settings = Setting.defaults();
  private Headless<Headless.EmptyApp> game;
  private Headless.EmptyApp app;
  private SoundState sounds;

  @Override
  protected void setUp() {
    game = Headless.launch();
    app = game.app();
    sounds = new SoundState(settings, TestAudio.FIRST_TRACK);
    game.run(() -> app.getStateManager().attach(sounds));
    game.frames(2);
  }

  @Override
  protected void tearDown() {
    game.close();
  }

  private void choose(final Setting setting, final int choice) {
    game.run(() -> setting.select(settings, choice));
    game.frames(2);
  }

  public void testMasterVolumeSetsTheListener() {
    choose(Setting.MASTER_VOLUME, 5);
    assertEquals(0.5f, game.call(() -> app.getListener().getVolume()), 1e-6f);
  }

  public void testMusicVolumeSetsEveryTrack() {
    choose(Setting.MUSIC_VOLUME, 3);
    for (final TestAudio music : List.of(TestAudio.FIRST_TRACK, TestAudio.SECOND_TRACK)) {
      assertEquals(music.name(), 0.3f, game.call(() -> sounds.getMusic(music).getVolume()),
          1e-6f);
    }
  }

  public void testEffectsVolumeSetsEveryEffect() {
    choose(Setting.EFFECTS_VOLUME, 7);
    for (final TestAudio sound : List.of(TestAudio.FIRST_EFFECT, TestAudio.SECOND_EFFECT)) {
      assertEquals(sound.name(), 0.7f, game.call(() -> sounds.getEffect(sound).getVolume()),
          1e-6f);
    }
  }

  public void testZeroMutes() {
    choose(Setting.MASTER_VOLUME, 0);
    assertEquals(0f, game.call(() -> app.getListener().getVolume()), 0f);
  }

  public void testTracksLoop() {
    assertTrue(game.call(() -> sounds.getMusic(TestAudio.SECOND_TRACK).isLooping()));
  }

  public void testEffectsPlayOnce() {
    assertFalse(game.call(() -> sounds.getEffect(TestAudio.FIRST_EFFECT).isLooping()));
  }

  public void testAFileLoadsOnce() {
    assertSame(game.call(() -> sounds.getEffect(TestAudio.FIRST_EFFECT)),
        game.call(() -> sounds.getEffect(TestAudio.FIRST_EFFECT)));
  }

  public void testTheFirstTrackPlaysFirst() {
    assertEquals(TestAudio.FIRST_TRACK, game.call(sounds::getTrack));
  }

  public void testSwitchingTracks() {
    game.run(() -> sounds.playMusic(TestAudio.SECOND_TRACK));
    assertEquals(TestAudio.SECOND_TRACK, game.call(sounds::getTrack));
  }

  public void testSwitchingBackToTheMenuTrack() {
    game.run(() -> sounds.playMusic(TestAudio.SECOND_TRACK));
    game.run(() -> sounds.playMusic(TestAudio.FIRST_TRACK));
    assertEquals(TestAudio.FIRST_TRACK, game.call(sounds::getTrack));
  }

  public void testPlayingWithoutASoundCardIsSilent() {
    game.run(() -> sounds.play(TestAudio.SECOND_EFFECT));
    assertTrue(game.call(sounds::isEnabled));
  }
}
