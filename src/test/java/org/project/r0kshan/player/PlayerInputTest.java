package org.project.r0kshan.player;

import com.jme3.math.Vector3f;
import com.jme3.system.AppSettings;
import junit.framework.TestCase;
import org.project.r0kshan.climb.ClimbInput;
import org.project.r0kshan.input.ControlBindings;
import org.project.r0kshan.input.Controls;
import org.project.r0kshan.input.FakeGamepads;
import org.project.r0kshan.input.PadAxis;
import org.project.r0kshan.input.PadButton;
import org.project.r0kshan.settings.Setting;

/** The player's input read from a gamepad: what the actions turn into for movement and look. */
public class PlayerInputTest extends TestCase {
  private final FakeGamepads pad = new FakeGamepads();
  private final Controls<PlayerTestAction> controls = new Controls<>(
      new ControlBindings<>(PlayerTestAction.class), PlayerTestAction.class, pad);
  private final AppSettings settings = Setting.defaults();
  private final PlayerInput<PlayerTestAction> input =
      new PlayerInput<>(controls, PlayerTestAction::forPlayer, settings);

  private void frame() {
    controls.update(0f);
  }

  public void testNothingPressedStandsStill() {
    frame();
    assertFalse(input.isMoving());
  }

  public void testStickForwardAndLeftCombine() {
    pad.push(PadAxis.LEFT_Y, -1f);
    pad.push(PadAxis.LEFT_X, -1f);
    frame();
    assertEquals(new Vector3f(1, 0, 1), input.movement());
  }

  public void testSmallStickMovesStayInsideTheDeadZone() {
    pad.push(PadAxis.LEFT_Y, -0.1f);
    frame();
    assertFalse(input.isMoving());
  }

  public void testHalfwayStickIsHalfSpeedForward() {
    pad.push(PadAxis.LEFT_Y, -0.575f);
    frame();
    assertEquals(0.5f, input.movement().z, 1e-3f);
  }

  public void testSprintFollowsItsButton() {
    pad.press(PadButton.LEFT_STICK);
    frame();
    assertTrue(input.isSprinting());
  }

  public void testInactiveInputIgnoresEverything() {
    pad.push(PadAxis.LEFT_Y, -1f);
    pad.press(PadButton.LEFT_STICK);
    frame();
    input.setActive(false);
    assertFalse(input.isMoving() || input.isSprinting());
  }

  public void testBackClimbsDownAndLetsGoOfLedges() {
    pad.push(PadAxis.LEFT_Y, 1f);
    frame();
    assertEquals(new ClimbInput(true, -1f, 0f, true), input.climbInput());
  }

  public void testSidewaysClimbsToTheCharactersLeft() {
    pad.push(PadAxis.LEFT_X, -1f);
    frame();
    assertEquals(1f, input.climbInput().sideways(), 0f);
  }

  public void testLookStickTurnsRight() {
    pad.push(PadAxis.RIGHT_X, 1f);
    frame();
    assertEquals(1f, input.stickTurn(), 1e-6f);
  }

  public void testLookStickTiltsUp() {
    pad.push(PadAxis.RIGHT_Y, -1f);
    frame();
    assertEquals(1f, input.stickTilt(), 1e-6f);
  }

  public void testGamepadLookSpeedScalesTheStick() {
    Setting.STICK_SENSITIVITY.select(settings, 6);
    pad.push(PadAxis.RIGHT_X, 1f);
    frame();
    assertEquals(2f, input.stickTurn(), 1e-6f);
  }

  public void testMouseSensitivityComesFromTheSettings() {
    Setting.MOUSE_SENSITIVITY.select(settings, 0);
    assertEquals(0.25f, input.mouseScale(), 1e-6f);
  }

  public void testInvertYComesFromTheSettings() {
    Setting.INVERT_Y.select(settings, 1);
    assertTrue(input.isInvertedY());
  }

  public void testJumpRunsItsListeners() {
    final int[] jumps = {0};
    input.onJump(() -> jumps[0]++);
    pad.press(PadButton.SOUTH);
    frame();
    assertEquals(1, jumps[0]);
  }
}
