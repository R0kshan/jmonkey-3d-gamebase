package org.project.r0kshan.climb;

/**
 * What the character is doing on a ledge or a climbing wall.
 */
public enum ClimbPhase {
  /** Not climbing: walking, running and jumping as usual. */
  NONE,
  /** Hanging still from a ledge by the hands. */
  HANGING,
  /** Hanging and moving sideways along the ledge. */
  SHIMMYING,
  /** Pulling up from the ledge, or climbing straight onto a low one, to stand on top. */
  CLIMBING_UP,
  /** Holding still on a climbing wall. */
  WALL_HOLDING,
  /** Climbing a wall upwards or sideways. */
  WALL_CLIMBING,
  /** Climbing down a wall. */
  WALL_DESCENDING;

  /**
   * Whether this is one of the climbing-wall phases.
   *
   * @return true while on a climbing wall
   */
  public boolean isOnWall() {
    return this == WALL_HOLDING || this == WALL_CLIMBING || this == WALL_DESCENDING;
  }
}
