package org.project.r0kshan.character;

/** The character's animations, with the clip names a model uses unless told otherwise. */
public enum CharacterClip {
  IDLE("Idle"),
  RUN("Run"),
  SPRINT("Sprint"),
  PUSH("Push"),
  FALL("Fall"),
  JUMP("Jump"),
  PICK_UP("PickUp"),
  HANG("Hang"),
  SHIMMY("Shimmy"),
  CLIMB_UP("ClimbUp"),
  CLIMB_WALL_IDLE("ClimbWallIdle"),
  CLIMB_WALL_UP("ClimbWallUp"),
  CLIMB_WALL_DOWN("ClimbWallDown");

  private final String clipName;

  CharacterClip(final String clipName) {
    this.clipName = clipName;
  }

  /** Name of the animation clip in a model that keeps the default names. */
  public String getDefaultName() {
    return clipName;
  }
}
