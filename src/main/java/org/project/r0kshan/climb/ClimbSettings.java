package org.project.r0kshan.climb;

/**
 * How the character climbs, in metres and seconds: how fast it shimmies along ledges and climbs
 * walls, how long a pull up takes, how long after letting go it can grab again, and which ledges
 * it reaches by their height above its feet: below the step height they are steps, up to the
 * climb onto height it climbs straight onto them, and up to the grab height it hangs from them.
 */
public record ClimbSettings(float shimmySpeed, float wallClimbSpeed, float climbUpSeconds,
    float regrabDelay, float stepHeight, float climbOntoHeight, float grabHeight) {
  /** A person-sized character's reach, at a calm pace. */
  public static final ClimbSettings DEFAULT =
      new ClimbSettings(1.2f, 0.8f, 1f, 0.6f, 0.5f, 1.3f, 2.3f);

  /** What the character can do with a ledge this high above its feet. */
  public LedgeReach reachFor(final float heightAboveFeet) {
    final LedgeReach reach;
    if (heightAboveFeet < stepHeight || heightAboveFeet > grabHeight) {
      reach = LedgeReach.NONE;
    } else if (heightAboveFeet <= climbOntoHeight) {
      reach = LedgeReach.CLIMB_ONTO;
    } else {
      reach = LedgeReach.GRAB;
    }
    return reach;
  }
}
