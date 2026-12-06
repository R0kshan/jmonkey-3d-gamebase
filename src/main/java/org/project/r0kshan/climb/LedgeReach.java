package org.project.r0kshan.climb;

/**
 * What the character can do with a ledge, from its height above the character's feet.
 */
public enum LedgeReach {
  /** Too low to bother (the character steps over it) or out of reach. */
  NONE,
  /** Low enough to climb straight onto, without hanging first. */
  CLIMB_ONTO,
  /** Within arm's reach: grab it and hang. */
  GRAB;

  // Lower edges are steps: the character's capsule walks over them
  private static final float MIN_HEIGHT = 0.5f;
  // Up to about waist height, climbing on is one movement
  private static final float CLIMB_ONTO_MAX = 1.3f;
  /** Highest edge the hands reach above the feet, arms stretched up. */
  public static final float GRAB_MAX = 2.3f;

  /**
   * Classifies a ledge.
   *
   * @param heightAboveFeet height of the ledge's top above the character's feet, in metres
   * @return what the character can do with it
   */
  public static LedgeReach forHeight(final float heightAboveFeet) {
    final LedgeReach reach;
    if (heightAboveFeet < MIN_HEIGHT || heightAboveFeet > GRAB_MAX) {
      reach = NONE;
    } else if (heightAboveFeet <= CLIMB_ONTO_MAX) {
      reach = CLIMB_ONTO;
    } else {
      reach = GRAB;
    }
    return reach;
  }
}
