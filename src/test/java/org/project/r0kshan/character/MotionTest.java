package org.project.r0kshan.character;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.project.r0kshan.climb.ClimbPhase;

/** Checks which animation each kind of motion picks. */
public class MotionTest {
  private static Motion motion(final boolean moving, final boolean sprinting,
      final boolean pushing, final float airTime) {
    return new Motion(ClimbPhase.NONE, moving, sprinting, pushing, airTime, false, false, false);
  }

  @Test
  public void testStandingStillIdles() {
    assertEquals(CharacterClip.IDLE, motion(false, false, false, 0f).clip());
    assertEquals(CharacterClip.IDLE, motion(false, true, true, 0f).clip());
  }

  @Test
  public void testMovingRunsOrSprints() {
    assertEquals(CharacterClip.RUN, motion(true, false, false, 0f).clip());
    assertEquals(CharacterClip.RUN, motion(true, true, false, 0f).clip());
  }

  @Test
  public void testPushingWinsOverSprinting() {
    assertEquals(CharacterClip.PUSH, motion(true, true, true, 0f).clip());
  }

  @Test
  public void testShimmyLeftWinsOverRun() {
    assertEquals(CharacterClip.STRAFE_LEFT,
        new Motion(ClimbPhase.NONE, true, false, false, 0f, false, true, false).clip());
  }

  @Test
  public void testShimmyRightWinsOverRun() {
    assertEquals(CharacterClip.STRAFE_RIGHT,
        new Motion(ClimbPhase.NONE, true, false, false, 0f, false, false, true).clip());
  }

  @Test
  public void testBackwardsWalk() {
    assertEquals(CharacterClip.BACKWARD,
        new Motion(ClimbPhase.NONE, true, false, false, 0f, true, false, false).clip());
  }

  @Test
  public void testStrafeWinsOverBackwards() {
    assertEquals(CharacterClip.STRAFE_LEFT,
        new Motion(ClimbPhase.NONE, true, false, false, 0f, true, true, false).clip());
  }

  @Test
  public void testShortDropsDoNotLookLikeFalls() {
    assertEquals(CharacterClip.RUN, motion(true, false, false, 0.1f).clip());
    assertEquals(CharacterClip.FALL, motion(true, false, false, 0.6f).clip());
    assertEquals(CharacterClip.FALL, motion(false, false, false, 0.6f).clip());
  }

  @Test
  public void testClimbingClipsWinOverEverythingElse() {
    assertEquals(CharacterClip.HANG, new Motion(ClimbPhase.HANGING, true, true, true, 1f, false, false, false).clip());
    assertEquals(CharacterClip.SHIMMY_LEFT,
        new Motion(ClimbPhase.SHIMMYING_LEFT, true, false, false, 0f, false, false, false).clip());
    assertEquals(CharacterClip.SHIMMY_RIGHT,
        new Motion(ClimbPhase.SHIMMYING_RIGHT, true, false, false, 0f, false, false, false).clip());
    assertEquals(CharacterClip.CLIMB_UP,
        new Motion(ClimbPhase.CLIMBING_UP, false, false, false, 0f, false, false, false).clip());
    assertEquals(CharacterClip.CLIMB_WALL_UP,
        new Motion(ClimbPhase.WALL_CLIMBING, true, false, false, 0f, false, false, false).clip());
    assertEquals(CharacterClip.CLIMB_WALL_DOWN,
        new Motion(ClimbPhase.WALL_DESCENDING, true, false, false, 0f, false, false, false).clip());
    assertEquals(CharacterClip.CLIMB_WALL_IDLE,
        new Motion(ClimbPhase.WALL_HOLDING, false, false, false, 1f, false, false, false).clip());
    assertEquals(CharacterClip.SHIMMY_LEFT,
        new Motion(ClimbPhase.HANGING, false, false, false, 0f, false, true, false).clip());
    assertEquals(CharacterClip.SHIMMY_RIGHT,
        new Motion(ClimbPhase.WALL_CLIMBING, false, false, false, 0f, false, false, true).clip());
    assertTrue(new Motion(ClimbPhase.HANGING, false, false, false, 0f, false, false, false).isClimbing());
    assertFalse(motion(true, false, false, 0f).isClimbing());
  }

  @Test
  public void testEveryClipHasAName() {
    for (final CharacterClip clip : CharacterClip.values()) {
      assertFalse(clip.getClipName().isBlank());
    }
  }
}
