package org.project.r0kshan.audio;

/** The background music tracks, looped by {@link SoundState}. */
public enum Music {
  /** The 8-bit space theme of the main menu. */
  MENU("Chiptune.wav"),
  /** The calm loop played during a game. */
  GAME("Music.wav");

  private final String file;

  Music(final String file) {
    this.file = file;
  }

  /** The asset path of the track. */
  public String getAssetPath() {
    return Sound.FOLDER + file;
  }
}
