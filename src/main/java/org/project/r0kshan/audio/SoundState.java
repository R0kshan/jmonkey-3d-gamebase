package org.project.r0kshan.audio;

import com.jme3.app.Application;
import com.jme3.app.state.AppStateManager;
import com.jme3.app.state.BaseAppState;
import com.jme3.audio.AudioData;
import com.jme3.audio.AudioNode;
import com.jme3.audio.Listener;
import com.jme3.system.AppSettings;
import java.util.EnumMap;
import java.util.Map;
import org.project.r0kshan.settings.Setting;

/**
 * Plays the background music and the sound effects, at the volumes chosen in the settings. Silent
 * when the game runs without an audio device.
 */
public class SoundState extends BaseAppState {
  private static final String MUSIC = Sound.FOLDER + "Music.wav";

  private final AppSettings settings;
  private final Map<Sound, AudioNode> effects = new EnumMap<>(Sound.class);
  private AudioNode music;
  private boolean audible;

  /** Creates the state, reading the volumes from these settings as they change. */
  public SoundState(final AppSettings settings) {
    super();
    this.settings = settings;
  }

  /** Plays an effect through the sound state of this game, if it has one. */
  public static void play(final AppStateManager states, final Sound sound) {
    final SoundState sounds = states.getState(SoundState.class);
    if (sounds != null && sounds.isEnabled()) {
      sounds.play(sound);
    }
  }

  /** Plays an effect once, over any other sound. */
  public void play(final Sound sound) {
    if (audible) {
      effects.get(sound).playInstance();
    }
  }

  @Override
  protected void initialize(final Application app) {
    audible = app.getAudioRenderer() != null;
    music = new AudioNode(app.getAssetManager(), MUSIC, AudioData.DataType.Buffer);
    music.setPositional(false);
    music.setLooping(true);
    for (final Sound sound : Sound.values()) {
      final AudioNode effect = new AudioNode(app.getAssetManager(), sound.getAssetPath(),
          AudioData.DataType.Buffer);
      effect.setPositional(false);
      effects.put(sound, effect);
    }
  }

  @Override
  protected void cleanup(final Application app) {
    // Intentionally empty
  }

  @Override
  protected void onEnable() {
    if (audible) {
      music.play();
    }
  }

  @Override
  protected void onDisable() {
    if (audible) {
      music.stop();
    }
  }

  @Override
  public void update(final float tpf) {
    final Listener listener = getApplication().getListener();
    if (listener != null) {
      listener.setVolume(Setting.MASTER_VOLUME.fraction(settings));
    }
    music.setVolume(Setting.MUSIC_VOLUME.fraction(settings));
    final float effectsVolume = Setting.EFFECTS_VOLUME.fraction(settings);
    effects.values().forEach(effect -> effect.setVolume(effectsVolume));
  }

  /* default */ AudioNode getMusic() {
    return music;
  }

  /* default */ AudioNode getEffect(final Sound sound) {
    return effects.get(sound);
  }
}
