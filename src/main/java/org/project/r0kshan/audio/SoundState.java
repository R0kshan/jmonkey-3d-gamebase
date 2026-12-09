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
 * Plays one music track at a time and the sound effects, at the volumes chosen in the settings.
 * Silent when the game runs without an audio device.
 */
public class SoundState extends BaseAppState {
  private final AppSettings settings;
  private final Map<Sound, AudioNode> effects = new EnumMap<>(Sound.class);
  private final Map<Music, AudioNode> tracks = new EnumMap<>(Music.class);
  private Music track = Music.MENU;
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

  /** Switches the music of this game, if it has a sound state. */
  public static void playMusic(final AppStateManager states, final Music music) {
    final SoundState sounds = states.getState(SoundState.class);
    if (sounds != null) {
      sounds.playMusic(music);
    }
  }

  /** Switches to this track, from its start; the menu track plays until told otherwise. */
  public void playMusic(final Music music) {
    if (music != track) {
      if (audible && isEnabled()) {
        tracks.get(track).stop();
        tracks.get(music).play();
      }
      track = music;
    }
  }

  @Override
  protected void initialize(final Application app) {
    audible = app.getAudioRenderer() != null;
    for (final Music music : Music.values()) {
      final AudioNode loop = new AudioNode(app.getAssetManager(), music.getAssetPath(),
          AudioData.DataType.Buffer);
      loop.setPositional(false);
      loop.setLooping(true);
      tracks.put(music, loop);
    }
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
      tracks.get(track).play();
    }
  }

  @Override
  protected void onDisable() {
    if (audible) {
      tracks.get(track).stop();
    }
  }

  @Override
  public void update(final float tpf) {
    final Listener listener = getApplication().getListener();
    if (listener != null) {
      listener.setVolume(Setting.MASTER_VOLUME.fraction(settings));
    }
    final float musicVolume = Setting.MUSIC_VOLUME.fraction(settings);
    tracks.values().forEach(loop -> loop.setVolume(musicVolume));
    final float effectsVolume = Setting.EFFECTS_VOLUME.fraction(settings);
    effects.values().forEach(effect -> effect.setVolume(effectsVolume));
  }

  /** The track playing, or about to play once the sound state is enabled. */
  public Music getTrack() {
    return track;
  }

  /* default */ AudioNode getMusic(final Music music) {
    return tracks.get(music);
  }

  /* default */ AudioNode getEffect(final Sound sound) {
    return effects.get(sound);
  }
}
