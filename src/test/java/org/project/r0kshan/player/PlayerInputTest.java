package org.project.r0kshan.player;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.jme3.math.Vector3f;
import com.jme3.system.AppSettings;
import org.junit.jupiter.api.Test;
import org.project.r0kshan.GameAction;
import org.project.r0kshan.GameControls;
import org.project.r0kshan.climb.ClimbInput;
import org.project.r0kshan.input.ControlBindings;
import org.project.r0kshan.input.FakeGamepads;
import org.project.r0kshan.input.PadAxis;
import org.project.r0kshan.input.PadButton;
import org.project.r0kshan.settings.Setting;

/** The player's input read from a gamepad: what the actions turn into for movement and look. */
public class PlayerInputTest {
  private final FakeGamepads pad = new FakeGamepads();
  private final GameControls controls =
      new GameControls(new ControlBindings<>(GameAction.class), pad);
  private final AppSettings settings = Setting.defaults();
  private final PlayerInput input = new PlayerInput(controls, settings);

  private void frame() {
    controls.update(0f);
  }

  @Test
  public void testNothingPressedStandsStill() {
    frame();
    assertFalse(input.isMoving());
  }

  @Test
  public void testStickForwardAndLeftCombine() {
    pad.push(PadAxis.LEFT_Y, -1f);
    pad.push(PadAxis.LEFT_X, -1f);
    frame();
    assertEquals(new Vector3f(1, 0, 1), input.movement());
  }

  @Test
  public void testSmallStickMovesStayInsideTheDeadZone() {
    pad.push(PadAxis.LEFT_Y, -0.1f);
    frame();
    assertFalse(input.isMoving());
  }

  @Test
  public void testHalfwayStickIsHalfSpeedForward() {
    pad.push(PadAxis.LEFT_Y, -0.575f);
    frame();
    assertEquals(0.5f, input.movement().z, 1e-3f);
  }

  @Test
  public void testSprintFollowsItsButton() {
    pad.press(PadButton.LEFT_STICK);
    frame();
    assertTrue(input.isSprinting());
  }

  @Test
  public void testInactiveInputIgnoresEverything() {
    pad.push(PadAxis.LEFT_Y, -1f);
    pad.press(PadButton.LEFT_STICK);
    frame();
    input.setActive(false);
    assertFalse(input.isMoving() || input.isSprinting());
  }

  @Test
  public void testBackClimbsDownAndLetsGoOfLedges() {
    pad.push(PadAxis.LEFT_Y, 1f);
    frame();
    assertEquals(new ClimbInput(true, -1f, 0f, true), input.climbInput());
  }

  @Test
  public void testSidewaysClimbsToTheCharactersLeft() {
    pad.push(PadAxis.LEFT_X, -1f);
    frame();
    assertEquals(1f, input.climbInput().sideways(), 0f);
  }

  @Test
  public void testLookStickTurnsRight() {
    pad.push(PadAxis.RIGHT_X, 1f);
    frame();
    assertEquals(1f, input.stickTurn(), 1e-6f);
  }

  @Test
  public void testLookStickTiltsUp() {
    pad.push(PadAxis.RIGHT_Y, -1f);
    frame();
    assertEquals(1f, input.stickTilt(), 1e-6f);
  }

  @Test
  public void testGamepadLookSpeedScalesTheStick() {
    Setting.STICK_SENSITIVITY.select(settings, 6);
    pad.push(PadAxis.RIGHT_X, 1f);
    frame();
    assertEquals(2f, input.stickTurn(), 1e-6f);
  }

  @Test
  public void testMouseSensitivityComesFromTheSettings() {
    Setting.MOUSE_SENSITIVITY.select(settings, 0);
    assertEquals(0.25f, input.mouseScale(), 1e-6f);
  }

  @Test
  public void testInvertYComesFromTheSettings() {
    Setting.INVERT_Y.select(settings, 1);
    assertTrue(input.isInvertedY());
  }

  @Test
  public void testIsMovingBackwardsWhenBackwardPressed() {
    pad.push(PadAxis.LEFT_Y, 1f);
    frame();
    assertTrue(input.isMovingBackwards());
  }

  @Test
  public void testIsMovingBackwardsFalseWhenInactive() {
    pad.push(PadAxis.LEFT_Y, 1f);
    frame();
    input.setActive(false);
    assertFalse(input.isMovingBackwards());
  }

  @Test
  public void testIsStrafeLeftWhenLeftPressed() {
    pad.push(PadAxis.LEFT_X, -1f);
    frame();
    assertTrue(input.isStrafeLeft());
  }

  @Test
  public void testIsStrafeRightWhenRightPressed() {
    pad.push(PadAxis.LEFT_X, 1f);
    frame();
    assertTrue(input.isStrafeRight());
  }
}
