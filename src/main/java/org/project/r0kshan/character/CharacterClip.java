package org.project.r0kshan.character;

/** The character's animations, by the clip names in its model. */
public enum CharacterClip {
  IDLE("Idle"),
  RUN("Run"),
  SPRINT("Sprint"),
  PUSH("Push"),
  FALL("Fall"),
  JUMP("Jump"),
  PICK_UP("PickUp"),
  HANG("Hang"),
  SHIMMY_LEFT("ShimmyLeft"),
  SHIMMY_RIGHT("ShimmyRight"),
  STRAFE_LEFT("StrafeLeft"),
  STRAFE_RIGHT("StrafeRight"),
  CLIMB_UP("ClimbUp"),
  CLIMB_WALL_IDLE("ClimbWallIdle"),
  CLIMB_WALL_UP("ClimbWallUp"),
  CLIMB_WALL_DOWN("ClimbWallDown"),
  BACKWARD("WalkBack");

  private final String clipName;

  CharacterClip(final String clipName) {
    this.clipName = clipName;
  }

  /** Name of the animation clip in the model. */
  public String getClipName() {
    return clipName;
  }
}
