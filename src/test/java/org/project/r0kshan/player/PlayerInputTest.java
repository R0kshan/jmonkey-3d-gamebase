package org.project.r0kshan.player;

import com.jme3.math.Vector3f;
import java.util.concurrent.atomic.AtomicInteger;
import junit.framework.TestCase;
import org.project.r0kshan.climb.ClimbInput;

public class PlayerInputTest extends TestCase {
  private final AtomicInteger jumps = new AtomicInteger();
  private final PlayerInput input = new PlayerInput(jumps::incrementAndGet);

  private void press(final String mapping) {
    input.onAction(mapping, true, 0f);
  }

  private void release(final String mapping) {
    input.onAction(mapping, false, 0f);
  }

  public void testNothingHeldStandsStill() {
    assertFalse(input.isMoving());
  }

  public void testForwardAndLeftCombine() {
    press(PlayerInput.FORWARD);
    press(PlayerInput.LEFT);
    assertEquals(new Vector3f(1, 0, 1), input.movement());
  }

  public void testOppositeKeysCancelOut() {
    press(PlayerInput.LEFT);
    press(PlayerInput.RIGHT);
    assertFalse(input.isMoving());
  }

  public void testReleasingAKeyStopsIt() {
    press(PlayerInput.BACKWARD);
    release(PlayerInput.BACKWARD);
    assertFalse(input.isMoving());
  }

  public void testJumpRunsOncePerPress() {
    press(PlayerInput.JUMP);
    release(PlayerInput.JUMP);
    press(PlayerInput.JUMP);
    assertEquals(2, jumps.get());
  }

  public void testHoldingJumpDoesNotRepeat() {
    press(PlayerInput.JUMP);
    release(PlayerInput.FORWARD);
    assertEquals(1, jumps.get());
  }

  public void testSprintAndTiltFollowTheirKeys() {
    press(PlayerInput.SPRINT);
    press(PlayerInput.ADJUST_TILT);
    assertTrue(input.isSprinting() && input.isAdjustingTilt());
  }

  public void testBackClimbsDownAndLetsGoOfLedges() {
    press(PlayerInput.BACKWARD);
    assertEquals(new ClimbInput(true, -1f, 0f, true), input.climbInput());
  }

  public void testSidewaysClimbsToTheCharactersLeft() {
    press(PlayerInput.LEFT);
    assertEquals(1f, input.climbInput().sideways(), 0f);
  }

  public void testInactiveInputIgnoresKeys() {
    input.setActive(false);
    press(PlayerInput.FORWARD);
    press(PlayerInput.JUMP);
    assertFalse(input.isMoving() || jumps.get() > 0);
  }

  public void testDeactivatingLetsGoOfHeldKeys() {
    press(PlayerInput.FORWARD);
    input.setActive(false);
    input.setActive(true);
    assertFalse(input.isMoving());
  }
}
