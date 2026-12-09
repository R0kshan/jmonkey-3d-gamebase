package org.project.r0kshan.player;

import com.jme3.input.InputManager;
import com.jme3.input.KeyInput;
import com.jme3.input.MouseInput;
import com.jme3.input.controls.ActionListener;
import com.jme3.input.controls.KeyTrigger;
import com.jme3.input.controls.MouseButtonTrigger;
import com.jme3.input.controls.Trigger;
import com.jme3.math.Vector3f;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.project.r0kshan.climb.ClimbInput;

/**
 * The player's keys and mouse buttons, by physical position: W is Z on an AZERTY keyboard. The keys
 * do nothing while inactive.
 */
public class PlayerInput implements ActionListener {
  /** Mapping names, also usable to drive the input from code. */
  public static final String FORWARD = "Forward";
  public static final String BACKWARD = "Backward";
  public static final String LEFT = "Left";
  public static final String RIGHT = "Right";
  public static final String SPRINT = "Sprint";
  public static final String JUMP = "Jump";
  public static final String ADJUST_TILT = "AdjustTilt";

  private static final Map<String, Trigger> TRIGGERS = Map.of(
      FORWARD, new KeyTrigger(KeyInput.KEY_W),
      BACKWARD, new KeyTrigger(KeyInput.KEY_S),
      LEFT, new KeyTrigger(KeyInput.KEY_A),
      RIGHT, new KeyTrigger(KeyInput.KEY_D),
      SPRINT, new KeyTrigger(KeyInput.KEY_LSHIFT),
      JUMP, new KeyTrigger(KeyInput.KEY_SPACE),
      ADJUST_TILT, new MouseButtonTrigger(MouseInput.BUTTON_LEFT));

  private final Set<String> held = new HashSet<>();
  private final Runnable onJump;
  private boolean active = true;

  /** Creates the input; the jump action runs once per press of the jump key. */
  public PlayerInput(final Runnable onJump) {
    this.onJump = onJump;
  }

  /** Maps the keys and starts listening to them. */
  public void register(final InputManager input) {
    TRIGGERS.forEach(input::addMapping);
    input.addListener(this, TRIGGERS.keySet().toArray(new String[0]));
  }

  /** Stops listening and removes the mappings. */
  public void unregister(final InputManager input) {
    input.removeListener(this);
    TRIGGERS.keySet().forEach(input::deleteMapping);
    held.clear();
  }

  /** Starts or stops reacting to the keys; stopping lets go of every held key. */
  public void setActive(final boolean active) {
    this.active = active;
    held.clear();
  }

  @Override
  public void onAction(final String name, final boolean isPressed, final float tpf) {
    if (active && isPressed) {
      held.add(name);
    } else {
      held.remove(name);
    }
    if (active && isPressed && JUMP.equals(name)) {
      onJump.run();
    }
  }

  /** Held movement keys relative to the camera: x is left (+1) or right (-1), z forward or back. */
  public Vector3f movement() {
    return new Vector3f(axis(LEFT, RIGHT), 0, axis(FORWARD, BACKWARD));
  }

  /** Whether any movement key moves the character. */
  public boolean isMoving() {
    return movement().lengthSquared() > 0;
  }

  /** Whether the sprint key is held. */
  public boolean isSprinting() {
    return held.contains(SPRINT);
  }

  /** Whether the mouse should tilt the camera up and down. */
  public boolean isAdjustingTilt() {
    return held.contains(ADJUST_TILT);
  }

  /** The keys as climbing controls: forward and back climb walls, back lets go of ledges. */
  public ClimbInput climbInput() {
    final Vector3f keys = movement();
    return new ClimbInput(isMoving(), keys.z, keys.x, held.contains(BACKWARD));
  }

  private float axis(final String positive, final String negative) {
    return weight(positive) - weight(negative);
  }

  private float weight(final String mapping) {
    return held.contains(mapping) ? 1f : 0f;
  }
}
