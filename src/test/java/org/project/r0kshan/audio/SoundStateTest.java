package org.project.r0kshan.audio;

import com.jme3.system.AppSettings;
import junit.framework.TestCase;
import org.project.r0kshan.Headless;
import org.project.r0kshan.settings.Setting;

/** The audio settings reach the listener, the music and every effect. */
public class SoundStateTest extends TestCase {
  private final AppSettings settings = Setting.defaults();
  private Headless<Headless.EmptyApp> game;
  private Headless.EmptyApp app;
  private SoundState sounds;

  @Override
  protected void setUp() {
    game = Headless.launch();
    app = game.app();
    sounds = new SoundState(settings);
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

  public void testMusicVolumeSetsTheMusic() {
    choose(Setting.MUSIC_VOLUME, 3);
    assertEquals(0.3f, game.call(() -> sounds.getMusic().getVolume()), 1e-6f);
  }

  public void testEffectsVolumeSetsEveryEffect() {
    choose(Setting.EFFECTS_VOLUME, 7);
    for (final Sound sound : Sound.values()) {
      assertEquals(sound.name(), 0.7f, game.call(() -> sounds.getEffect(sound).getVolume()),
          1e-6f);
    }
  }

  public void testZeroMutes() {
    choose(Setting.MASTER_VOLUME, 0);
    assertEquals(0f, game.call(() -> app.getListener().getVolume()), 0f);
  }

  public void testMusicLoops() {
    assertTrue(game.call(() -> sounds.getMusic().isLooping()));
  }

  public void testPlayingWithoutASoundCardIsSilent() {
    game.run(() -> sounds.play(Sound.PICKUP));
    assertTrue(game.call(sounds::isEnabled));
  }
}
