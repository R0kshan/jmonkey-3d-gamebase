package org.project.r0kshan.example;

import org.project.r0kshan.audio.AudioAsset;

/** The example's sound effects. */
public enum Sound implements AudioAsset {
  CLICK("Click.wav"),
  JUMP("Jump.wav"),
  PICKUP("Pickup.wav");

  /** Where the sounds are, under the assets root. */
  public static final String FOLDER = "Sounds/";

  private final String file;

  Sound(final String file) {
    this.file = file;
  }

  @Override
  public String getAssetPath() {
    return FOLDER + file;
  }
}
