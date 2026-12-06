package org.project.r0kshan.character;

import org.project.r0kshan.climb.ClimbPhase;

/**
 * What the character is doing this frame, which decides its animation: its climb phase,
 * whether a movement key and the sprint key are held, whether it pushes a movable interactable, and
 * the seconds since it last stood on something (0 on the ground).
 */
public record Motion(ClimbPhase climb, boolean moving, boolean sprinting, boolean pushing,
    float airTime) {

  // Stepping off a stair leaves the ground for a moment; only longer drops look like falls
  private static final float FALL_DELAY = 0.25f;

  /**
   * Whether the character is on a ledge; climbing animations then win over jumping.
   *
   * @return true while hanging, shimmying or climbing up
   */
  public boolean isClimbing() {
    return climb != ClimbPhase.NONE;
  }

  /**
   * The full-body animation for this motion, when the character is not jumping.
   *
   * @return the clip to play
   */
  public CharacterClip clip() {
    return switch (climb) {
      case NONE -> groundClip();
      case HANGING -> CharacterClip.HANG;
      case SHIMMYING -> CharacterClip.SHIMMY;
      case CLIMBING_UP -> CharacterClip.CLIMB_UP;
      case WALL_HOLDING -> CharacterClip.CLIMB_WALL_IDLE;
      case WALL_CLIMBING -> CharacterClip.CLIMB_WALL_UP;
      case WALL_DESCENDING -> CharacterClip.CLIMB_WALL_DOWN;
    };
  }

  private CharacterClip groundClip() {
    final CharacterClip clip;
    if (airTime > FALL_DELAY) {
      clip = CharacterClip.FALL;
    } else if (moving) {
      clip = movingClip();
    } else {
      clip = CharacterClip.IDLE;
    }
    return clip;
  }

  private CharacterClip movingClip() {
    final CharacterClip clip;
    if (pushing) {
      clip = CharacterClip.PUSH;
    } else if (sprinting) {
      clip = CharacterClip.SPRINT;
    } else {
      clip = CharacterClip.RUN;
    }
    return clip;
  }
}
