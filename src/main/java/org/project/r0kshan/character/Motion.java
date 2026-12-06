package org.project.r0kshan.character;

/**
 * What the character is doing this frame, which decides its animation.
 *
 * @param moving a movement key is held
 * @param sprinting the sprint key is held
 * @param pushing a movable prop is right in front of the character as it moves
 * @param airTime seconds since the character last stood on something; 0 on the ground
 */
public record Motion(boolean moving, boolean sprinting, boolean pushing, float airTime) {

  // Stepping off a stair leaves the ground for a moment; only longer drops look like falls
  private static final float FALL_DELAY = 0.25f;

  /**
   * The full-body animation for this motion, when the character is not jumping.
   *
   * @return the clip to play
   */
  public CharacterClip clip() {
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
