package org.project.r0kshan;

import com.jme3.input.KeyInput;
import com.jme3.input.MouseInput;
import java.util.List;
import org.project.r0kshan.input.Binding;
import org.project.r0kshan.input.ControlAction;
import org.project.r0kshan.input.PadAxis;
import org.project.r0kshan.input.PadButton;

/**
 * Everything the player does with the keyboard, mouse or a gamepad, with its default bindings.
 * Keys are physical positions: W is Z on an AZERTY keyboard. Menu and camera-stick actions cannot
 * be rebound, so the menus always work.
 */
public enum GameAction implements ControlAction {
  FORWARD("Move forward", true, key(KeyInput.KEY_W), axis(PadAxis.LEFT_Y, false)),
  BACKWARD("Move back", true, key(KeyInput.KEY_S), axis(PadAxis.LEFT_Y, true)),
  LEFT("Move left", true, key(KeyInput.KEY_A), axis(PadAxis.LEFT_X, false)),
  RIGHT("Move right", true, key(KeyInput.KEY_D), axis(PadAxis.LEFT_X, true)),
  SPRINT("Sprint", true, key(KeyInput.KEY_LSHIFT), pad(PadButton.LEFT_STICK)),
  JUMP("Jump", true, key(KeyInput.KEY_SPACE), pad(PadButton.SOUTH)),
  INTERACT("Interact", true, key(KeyInput.KEY_E), pad(PadButton.WEST)),
  TILT_CAMERA("Hold to tilt the camera", true, new Binding.Mouse(MouseInput.BUTTON_LEFT)),
  LOOK_LEFT("Look left", false, axis(PadAxis.RIGHT_X, false)),
  LOOK_RIGHT("Look right", false, axis(PadAxis.RIGHT_X, true)),
  LOOK_UP("Look up", false, axis(PadAxis.RIGHT_Y, false)),
  LOOK_DOWN("Look down", false, axis(PadAxis.RIGHT_Y, true)),
  PAUSE("Pause", false, key(KeyInput.KEY_ESCAPE), pad(PadButton.START)),
  MENU_UP("Menu up", false, key(KeyInput.KEY_UP), pad(PadButton.DPAD_UP),
      axis(PadAxis.LEFT_Y, false)),
  MENU_DOWN("Menu down", false, key(KeyInput.KEY_DOWN), pad(PadButton.DPAD_DOWN),
      axis(PadAxis.LEFT_Y, true)),
  MENU_LEFT("Menu left", false, key(KeyInput.KEY_LEFT), pad(PadButton.DPAD_LEFT),
      axis(PadAxis.LEFT_X, false)),
  MENU_RIGHT("Menu right", false, key(KeyInput.KEY_RIGHT), pad(PadButton.DPAD_RIGHT),
      axis(PadAxis.LEFT_X, true)),
  MENU_CONFIRM("Menu confirm", false, key(KeyInput.KEY_RETURN), pad(PadButton.SOUTH)),
  MENU_BACK("Menu back", false, pad(PadButton.EAST)),
  MENU_CLICK("Menu click", false, new Binding.Mouse(MouseInput.BUTTON_LEFT)),
  MENU_CLICK_BACK("Menu right click", false, new Binding.Mouse(MouseInput.BUTTON_RIGHT));

  private final String label;
  private final boolean rebindable;
  private final List<Binding> defaults;

  GameAction(final String label, final boolean rebindable, final Binding... defaults) {
    this.label = label;
    this.rebindable = rebindable;
    this.defaults = List.of(defaults);
  }

  private static Binding key(final int keyCode) {
    return new Binding.Key(keyCode);
  }

  private static Binding pad(final PadButton button) {
    return new Binding.Button(button);
  }

  private static Binding axis(final PadAxis axis, final boolean positive) {
    return new Binding.Axis(axis, positive);
  }

  @Override
  public String getLabel() {
    return label;
  }

  @Override
  public List<Binding> getDefaults() {
    return defaults;
  }

  @Override
  public boolean isRebindable() {
    return rebindable;
  }
}
