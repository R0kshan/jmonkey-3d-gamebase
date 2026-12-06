package org.project.r0kshan.character;

import junit.framework.TestCase;
import org.project.r0kshan.climb.ClimbPhase;

/**
 * Checks which animation each kind of motion picks.
 */
public class MotionTest extends TestCase {

  private static Motion motion(final boolean moving, final boolean sprinting,
      final boolean pushing, final float airTime) {
    return new Motion(ClimbPhase.NONE, moving, sprinting, pushing, airTime);
  }

  public void testStandingStillIdles() {
    assertEquals(CharacterClip.IDLE, motion(false, false, false, 0f).clip());
    // Holding sprint or touching an interactable does nothing without moving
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

  public void testClimbingClipsWinOverEverythingElse() {
    assertEquals(CharacterClip.HANG, new Motion(ClimbPhase.HANGING, true, true, true, 1f).clip());
    assertEquals(CharacterClip.SHIMMY,
        new Motion(ClimbPhase.SHIMMYING, true, false, false, 0f).clip());
    assertEquals(CharacterClip.CLIMB_UP,
        new Motion(ClimbPhase.CLIMBING_UP, false, false, false, 0f).clip());
    assertEquals(CharacterClip.CLIMB_WALL_UP,
        new Motion(ClimbPhase.WALL_CLIMBING, true, false, false, 0f).clip());
    assertEquals(CharacterClip.CLIMB_WALL_DOWN,
        new Motion(ClimbPhase.WALL_DESCENDING, true, false, false, 0f).clip());
    assertEquals(CharacterClip.CLIMB_WALL_IDLE,
        new Motion(ClimbPhase.WALL_HOLDING, false, false, false, 1f).clip());
    assertTrue(new Motion(ClimbPhase.HANGING, false, false, false, 0f).isClimbing());
    assertFalse(motion(true, false, false, 0f).isClimbing());
  }

  public void testEveryClipHasAName() {
    for (final CharacterClip clip : CharacterClip.values()) {
      assertFalse(clip.getClipName().isBlank());
    }
  }
}
