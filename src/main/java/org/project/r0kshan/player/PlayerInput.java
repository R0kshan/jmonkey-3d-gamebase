package org.project.r0kshan.player;

import com.jme3.math.Vector3f;
import com.jme3.system.AppSettings;
import java.util.function.Function;
import org.project.r0kshan.climb.ClimbInput;
import org.project.r0kshan.input.ControlAction;
import org.project.r0kshan.input.Controls;
import org.project.r0kshan.input.Subscription;
import org.project.r0kshan.settings.Setting;

/**
 * The player's actions this frame, read from any game's controls; all idle while inactive.
 *
 * @param <A> the game's actions
 */
public class PlayerInput<A extends Enum<A> & ControlAction> implements LookInput {
  private final Controls<A> controls;
  private final Function<PlayerControl, A> actions;
  private final AppSettings settings;
  private boolean active = true;

  /**
   * Reads these controls, through the game's action for each part the player plays, with the look
   * settings from these settings.
   */
  public PlayerInput(final Controls<A> controls, final Function<PlayerControl, A> actions,
      final AppSettings settings) {
    this.controls = controls;
    this.actions = actions;
    this.settings = settings;
  }

  /** Runs this each time jump is pressed, until the subscription is cancelled. */
  public Subscription onJump(final Runnable listener) {
    return controls.onPress(actions.apply(PlayerControl.JUMP), listener);
  }

  /** Starts or stops reading the controls. */
  public void setActive(final boolean active) {
    this.active = active;
  }

  /** Whether the controls are read. */
  public boolean isActive() {
    return active;
  }

  private float value(final PlayerControl control) {
    return active ? controls.value(actions.apply(control)) : 0f;
  }

  private boolean held(final PlayerControl control) {
    return active && controls.isHeld(actions.apply(control));
  }

  /** Where the player wants to go, relative to the camera: x left (+) or right, z forward (+). */
  public Vector3f movement() {
    return new Vector3f(value(PlayerControl.LEFT) - value(PlayerControl.RIGHT), 0,
        value(PlayerControl.FORWARD) - value(PlayerControl.BACKWARD));
  }

  /** Whether the player wants to move. */
  public boolean isMoving() {
    return movement().lengthSquared() > 0;
  }

  /** Whether sprint is held. */
  public boolean isSprinting() {
    return held(PlayerControl.SPRINT);
  }

  /** The controls as climbing input: forward and back climb walls, back lets go of ledges. */
  public ClimbInput climbInput() {
    final Vector3f wanted = movement();
    return new ClimbInput(isMoving(), wanted.z, wanted.x, held(PlayerControl.BACKWARD));
  }

  @Override
  public boolean isTilting() {
    return held(PlayerControl.TILT_CAMERA);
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
    return (value(PlayerControl.LOOK_RIGHT) - value(PlayerControl.LOOK_LEFT))
        * Setting.STICK_SENSITIVITY.factor(settings);
  }

  @Override
  public float stickTilt() {
    return (value(PlayerControl.LOOK_UP) - value(PlayerControl.LOOK_DOWN))
        * Setting.STICK_SENSITIVITY.factor(settings);
  }
}
