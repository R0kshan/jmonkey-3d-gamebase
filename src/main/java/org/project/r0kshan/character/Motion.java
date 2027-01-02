package org.project.r0kshan.character;

import org.project.r0kshan.climb.ClimbPhase;

/**
 * What the character is doing this frame, which decides its animation: its climb phase, whether a
 * movement key and the sprint key are held, whether it pushes a movable interactable, and the
 * seconds since it last stood on something (0 on the ground).
 */
public record Motion(ClimbPhase climb, boolean moving, boolean sprinting, boolean pushing,
    float airTime, boolean backwards, boolean strafeLeft, boolean strafeRight) {
  private static final float FALL_DELAY = 0.5f;

  /** Whether the character is on a ledge; climbing animations then win over jumping. */
  public boolean isClimbing() {
    return climb != ClimbPhase.NONE;
  }

  /** The full-body animation for this motion, when the character is not jumping. */
  public CharacterClip clip() {
    final CharacterClip result;
    if (climb == ClimbPhase.NONE) {
      result = groundClip();
    } else if (strafeLeft) {
      result = CharacterClip.SHIMMY_LEFT;
    } else if (strafeRight) {
      result = CharacterClip.SHIMMY_RIGHT;
    } else {
      result = climbClip();
    }
    return result;
  }

  private CharacterClip climbClip() {
    return switch (climb) {
      case HANGING -> CharacterClip.HANG;
      case SHIMMYING_LEFT -> CharacterClip.SHIMMY_LEFT;
      case SHIMMYING_RIGHT -> CharacterClip.SHIMMY_RIGHT;
      case CLIMBING_UP -> CharacterClip.CLIMB_UP;
      case WALL_HOLDING -> CharacterClip.CLIMB_WALL_IDLE;
      case WALL_CLIMBING -> CharacterClip.CLIMB_WALL_UP;
      case WALL_DESCENDING -> CharacterClip.CLIMB_WALL_DOWN;
      default -> CharacterClip.IDLE;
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
    } else if (strafeLeft) {
      clip = CharacterClip.STRAFE_LEFT;
    } else if (strafeRight) {
      clip = CharacterClip.STRAFE_RIGHT;
    } else if (backwards) {
      clip = CharacterClip.BACKWARD;
    } else {
      clip = CharacterClip.RUN;
    }
    return clip;
  }
}
