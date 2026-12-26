package org.project.r0kshan.climb;

/** What the character is doing on a ledge or a climbing wall. */
public enum ClimbPhase {
  NONE,
  HANGING,
  SHIMMYING_LEFT,
  SHIMMYING_RIGHT,
  CLIMBING_UP,
  WALL_HOLDING,
  WALL_CLIMBING,
  WALL_DESCENDING;

  /** The shimmy phase for a sideways input: positive is left, negative is right. */
  public static ClimbPhase shimmying(final float sideways) {
    return sideways > 0 ? SHIMMYING_LEFT : SHIMMYING_RIGHT;
  }

  /** Whether the character hangs from a ledge, still or shimmying. */
  public boolean isOnLedge() {
    return this == HANGING || this == SHIMMYING_LEFT || this == SHIMMYING_RIGHT;
  }

  /** Whether this is one of the climbing-wall phases. */
  public boolean isOnWall() {
    return this == WALL_HOLDING || this == WALL_CLIMBING || this == WALL_DESCENDING;
  }
}
