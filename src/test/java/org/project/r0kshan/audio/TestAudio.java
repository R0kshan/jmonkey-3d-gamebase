package org.project.r0kshan.audio;

/** Sound files of the example game, to play in tests. */
public enum TestAudio implements AudioAsset {
  FIRST_TRACK("Sounds/Chiptune.wav"),
  SECOND_TRACK("Sounds/Music.wav"),
  FIRST_EFFECT("Sounds/Jump.wav"),
  SECOND_EFFECT("Sounds/Pickup.wav");

  private final String path;

  TestAudio(final String path) {
    this.path = path;
  }

  @Override
  public String getAssetPath() {
    return path;
  }
}
