package org.project.r0kshan.character;

/**
 * The character's animations, by the clip names in its model.
 */
public enum CharacterClip {
  IDLE("Idle"),
  RUN("Run"),
  SPRINT("Sprint"),
  PUSH("Push"),
  FALL("Fall"),
  JUMP("Jump"),
  /** Played on the upper body only, over whatever the legs are doing. */
  PICK_UP("PickUp");

  private final String clipName;

  CharacterClip(final String clipName) {
    this.clipName = clipName;
  }

  /**
   * Name of the animation clip in the model.
   *
   * @return the clip name, such as {@code Run}
   */
  public String getClipName() {
    return clipName;
  }
}
