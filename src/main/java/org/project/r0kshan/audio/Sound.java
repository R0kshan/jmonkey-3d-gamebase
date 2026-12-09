package org.project.r0kshan.audio;

/** The sound effects, played by {@link SoundState}. */
public enum Sound {
  CLICK("Click.wav"),
  JUMP("Jump.wav"),
  PICKUP("Pickup.wav");

  /** Where the sounds are, under the assets root. */
  public static final String FOLDER = "Sounds/";

  private final String file;

  Sound(final String file) {
    this.file = file;
  }

  /** The asset path of the sound. */
  public String getAssetPath() {
    return FOLDER + file;
  }
}
