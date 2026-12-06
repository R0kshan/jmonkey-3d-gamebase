package org.project.r0kshan.climb;

/** What the character is doing on a ledge or a climbing wall. */
public enum ClimbPhase {
  NONE,
  HANGING,
  SHIMMYING,
  CLIMBING_UP,
  WALL_HOLDING,
  WALL_CLIMBING,
  WALL_DESCENDING;

  /** Whether this is one of the climbing-wall phases. */
  public boolean isOnWall() {
    return this == WALL_HOLDING || this == WALL_CLIMBING || this == WALL_DESCENDING;
  }
}
