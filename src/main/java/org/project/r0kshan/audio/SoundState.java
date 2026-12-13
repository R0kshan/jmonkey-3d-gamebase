package org.project.r0kshan.audio;

import com.jme3.app.Application;
import com.jme3.app.state.AppStateManager;
import com.jme3.app.state.BaseAppState;
import com.jme3.audio.AudioData;
import com.jme3.audio.AudioNode;
import com.jme3.audio.Listener;
import com.jme3.system.AppSettings;
import java.util.HashMap;
import java.util.Map;
import org.project.r0kshan.settings.Setting;

/**
 * Plays one music track at a time and any number of sound effects, at the volumes chosen in the
 * settings. Each file loads the first time it plays. Silent when the game runs without an audio
 * device.
 */
public class SoundState extends BaseAppState {
  private final AppSettings settings;
  private final Map<AudioAsset, AudioNode> effects = new HashMap<>();
  private final Map<AudioAsset, AudioNode> tracks = new HashMap<>();
  private AudioAsset track;
  private boolean audible;

  /** Creates the state, starting on this track, with the volumes from these settings. */
  public SoundState(final AppSettings settings, final AudioAsset firstTrack) {
    super();
    this.settings = settings;
    this.track = firstTrack;
  }

  /** Plays an effect through the sound state of this game, if it has one. */
  public static void play(final AppStateManager states, final AudioAsset sound) {
    final SoundState sounds = states.getState(SoundState.class);
    if (sounds != null && sounds.isEnabled()) {
      sounds.play(sound);
    }
  }

  /** Plays an effect once, over any other sound. */
  public void play(final AudioAsset sound) {
    if (audible) {
      getEffect(sound).playInstance();
    }
  }

  /** Switches the music of this game, if it has a sound state. */
  public static void playMusic(final AppStateManager states, final AudioAsset music) {
    final SoundState sounds = states.getState(SoundState.class);
    if (sounds != null) {
      sounds.playMusic(music);
    }
  }

  /** Switches to this track, from its start. */
  public void playMusic(final AudioAsset music) {
    if (!music.equals(track)) {
      if (audible && isEnabled()) {
        getMusic(track).stop();
        getMusic(music).play();
      }
      track = music;
    }
  }

  @Override
  protected void initialize(final Application app) {
    audible = app.getAudioRenderer() != null;
  }

  @Override
  protected void cleanup(final Application app) {
    // Intentionally empty
  }

  @Override
  protected void onEnable() {
    if (audible) {
      getMusic(track).play();
    }
  }

  @Override
  protected void onDisable() {
    if (audible) {
      getMusic(track).stop();
    }
  }

  @Override
  public void update(final float tpf) {
    final Listener listener = getApplication().getListener();
    if (listener != null) {
      listener.setVolume(Setting.MASTER_VOLUME.fraction(settings));
    }
    tracks.values().forEach(this::setMusicVolume);
    effects.values().forEach(this::setEffectsVolume);
  }

  /** The track playing, or about to play once the sound state is enabled. */
  public AudioAsset getTrack() {
    return track;
  }

  /* default */ AudioNode getMusic(final AudioAsset music) {
    return tracks.computeIfAbsent(music, asset -> {
      final AudioNode loop = load(asset);
      loop.setLooping(true);
      setMusicVolume(loop);
      return loop;
    });
  }

  /* default */ AudioNode getEffect(final AudioAsset sound) {
    return effects.computeIfAbsent(sound, asset -> {
      final AudioNode effect = load(asset);
      setEffectsVolume(effect);
      return effect;
    });
  }

  private AudioNode load(final AudioAsset asset) {
    final AudioNode node = new AudioNode(getApplication().getAssetManager(),
        asset.getAssetPath(), AudioData.DataType.Buffer);
    node.setPositional(false);
    return node;
  }

  private void setMusicVolume(final AudioNode loop) {
    loop.setVolume(Setting.MUSIC_VOLUME.fraction(settings));
  }

  private void setEffectsVolume(final AudioNode effect) {
    effect.setVolume(Setting.EFFECTS_VOLUME.fraction(settings));
  }
}
