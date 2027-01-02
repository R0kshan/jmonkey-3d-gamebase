package org.project.r0kshan.player;

import com.jme3.math.Vector3f;
import com.jme3.system.AppSettings;
import org.project.r0kshan.GameAction;
import org.project.r0kshan.climb.ClimbInput;
import org.project.r0kshan.input.Controls;
import org.project.r0kshan.settings.Setting;

/** The player's actions this frame, read from the controls; all idle while inactive. */
public class PlayerInput implements LookInput {
  private final Controls<GameAction> controls;
  private final AppSettings settings;
  private boolean active = true;

  /** Reads these controls, with the look settings from these settings. */
  public PlayerInput(final Controls<GameAction> controls, final AppSettings settings) {
    this.controls = controls;
    this.settings = settings;
  }

  /** Starts or stops reading the controls. */
  public void setActive(final boolean active) {
    this.active = active;
  }

  /** Whether the controls are read. */
  public boolean isActive() {
    return active;
  }

  private float value(final GameAction action) {
    return active ? controls.value(action) : 0f;
  }

  private boolean held(final GameAction action) {
    return active && controls.isHeld(action);
  }

  /** Where the player wants to go, relative to the camera: x left (+) or right, z forward (+). */
  public Vector3f movement() {
    return new Vector3f(value(GameAction.LEFT) - value(GameAction.RIGHT), 0,
        value(GameAction.FORWARD) - value(GameAction.BACKWARD));
  }

  /** Whether the player wants to move. */
  public boolean isMoving() {
    return movement().lengthSquared() > 0;
  }

  /** Whether the player wants to move backwards. */
  public boolean isMovingBackwards() {
    return active && value(GameAction.BACKWARD) > 0f;
  }

  /** Whether the player wants to strafe left. */
  public boolean isStrafeLeft() {
    return active && value(GameAction.LEFT) > 0f;
  }

  /** Whether the player wants to strafe right. */
  public boolean isStrafeRight() {
    return active && value(GameAction.RIGHT) > 0f;
  }

  /** Whether sprint is held. */
  public boolean isSprinting() {
    return held(GameAction.SPRINT);
  }

  /** The controls as climbing input: forward and back climb walls, back lets go of ledges. */
  public ClimbInput climbInput() {
    final Vector3f wanted = movement();
    return new ClimbInput(isMoving(), wanted.z, wanted.x, held(GameAction.BACKWARD));
  }

  @Override
  public boolean isTilting() {
    return held(GameAction.TILT_CAMERA);
  }

  @Override
  public float mouseScale() {
    return Setting.MOUSE_SENSITIVITY.factor(settings);
  }

  @Override
  public boolean isInvertedY() {
    return Setting.INVERT_Y.isOn(settings);
  }

  @Override
  public float stickTurn() {
    return (value(GameAction.LOOK_RIGHT) - value(GameAction.LOOK_LEFT))
        * Setting.STICK_SENSITIVITY.factor(settings);
  }

  @Override
  public float stickTilt() {
    return (value(GameAction.LOOK_UP) - value(GameAction.LOOK_DOWN))
        * Setting.STICK_SENSITIVITY.factor(settings);
  }
}
