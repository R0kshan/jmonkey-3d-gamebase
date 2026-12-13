package org.project.r0kshan.example;

import org.project.r0kshan.audio.AudioAsset;

/** The example's background music. */
public enum Music implements AudioAsset {
  /** The 8-bit space theme of the main menu. */
  MENU("Chiptune.wav"),
  /** The calm loop played during a game. */
  GAME("Music.wav");

  private final String file;

  Music(final String file) {
    this.file = file;
  }

  @Override
  public String getAssetPath() {
    return Sound.FOLDER + file;
  }
}
