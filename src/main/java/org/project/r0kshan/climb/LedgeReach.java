package org.project.r0kshan.climb;

/** What the character can do with a ledge, from its height above the character's feet. */
public enum LedgeReach {
  NONE,
  CLIMB_ONTO,
  GRAB;

  private static final float STEP_HEIGHT = 0.5f;
  private static final float CLIMB_ONTO_MAX = 1.3f;
  public static final float GRAB_MAX = 2.3f;

  /** Classifies a ledge. */
  public static LedgeReach forHeight(final float heightAboveFeet) {
    final LedgeReach reach;
    if (heightAboveFeet < STEP_HEIGHT || heightAboveFeet > GRAB_MAX) {
      reach = NONE;
    } else if (heightAboveFeet <= CLIMB_ONTO_MAX) {
      reach = CLIMB_ONTO;
    } else {
      reach = GRAB;
    }
    return reach;
  }
}
