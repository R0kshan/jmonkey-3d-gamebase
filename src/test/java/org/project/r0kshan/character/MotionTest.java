package org.project.r0kshan.character;

import junit.framework.TestCase;

/**
 * Checks which animation each kind of motion picks.
 */
public class MotionTest extends TestCase {

  private static Motion motion(final boolean moving, final boolean sprinting,
      final boolean pushing, final float airTime) {
    return new Motion(moving, sprinting, pushing, airTime);
  }

  public void testStandingStillIdles() {
    assertEquals(CharacterClip.IDLE, motion(false, false, false, 0f).clip());
    // Holding sprint or touching a prop does nothing without moving
    assertEquals(CharacterClip.IDLE, motion(false, true, true, 0f).clip());
  }

  public void testMovingRunsOrSprints() {
    assertEquals(CharacterClip.RUN, motion(true, false, false, 0f).clip());
    assertEquals(CharacterClip.SPRINT, motion(true, true, false, 0f).clip());
  }

  public void testPushingWinsOverSprinting() {
    assertEquals(CharacterClip.PUSH, motion(true, true, true, 0f).clip());
  }

  public void testShortDropsDoNotLookLikeFalls() {
    // Stepping down a stair leaves the ground for a few frames
    assertEquals(CharacterClip.RUN, motion(true, false, false, 0.1f).clip());
    assertEquals(CharacterClip.FALL, motion(true, false, false, 0.5f).clip());
    assertEquals(CharacterClip.FALL, motion(false, false, false, 0.5f).clip());
  }

  public void testEveryClipHasAName() {
    for (final CharacterClip clip : CharacterClip.values()) {
      assertFalse(clip.getClipName().isBlank());
    }
  }
}
