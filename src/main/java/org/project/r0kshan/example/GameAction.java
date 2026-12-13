package org.project.r0kshan.example;

import com.jme3.input.KeyInput;
import com.jme3.input.MouseInput;
import java.util.List;
import java.util.Map;
import org.project.r0kshan.input.Binding;
import org.project.r0kshan.input.ControlAction;
import org.project.r0kshan.input.PadAxis;
import org.project.r0kshan.input.PadButton;
import org.project.r0kshan.player.PlayerControl;

/**
 * Everything the player does with the keyboard, mouse or a gamepad, with its default bindings.
 * Keys are physical positions: W is Z on an AZERTY keyboard. Playing and the menus are separate
 * groups, so the same button can jump and confirm. Pause and the mouse clicks in menus cannot be
 * rebound, so there is always a way back.
 */
public enum GameAction implements ControlAction {
  FORWARD("Move forward", Group.PLAY, key(KeyInput.KEY_W), axis(PadAxis.LEFT_Y, false)),
  BACKWARD("Move back", Group.PLAY, key(KeyInput.KEY_S), axis(PadAxis.LEFT_Y, true)),
  LEFT("Move left", Group.PLAY, key(KeyInput.KEY_A), axis(PadAxis.LEFT_X, false)),
  RIGHT("Move right", Group.PLAY, key(KeyInput.KEY_D), axis(PadAxis.LEFT_X, true)),
  SPRINT("Sprint", Group.PLAY, key(KeyInput.KEY_LSHIFT), pad(PadButton.LEFT_STICK)),
  JUMP("Jump", Group.PLAY, key(KeyInput.KEY_SPACE), pad(PadButton.SOUTH)),
  INTERACT("Interact", Group.PLAY, key(KeyInput.KEY_E), pad(PadButton.WEST)),
  TILT_CAMERA("Hold to tilt the camera", Group.PLAY, new Binding.Mouse(MouseInput.BUTTON_LEFT)),
  LOOK_LEFT("Look left", Group.PLAY, axis(PadAxis.RIGHT_X, false)),
  LOOK_RIGHT("Look right", Group.PLAY, axis(PadAxis.RIGHT_X, true)),
  LOOK_UP("Look up", Group.PLAY, axis(PadAxis.RIGHT_Y, false)),
  LOOK_DOWN("Look down", Group.PLAY, axis(PadAxis.RIGHT_Y, true)),
  PAUSE("Pause", Group.FIXED, key(KeyInput.KEY_ESCAPE), pad(PadButton.START)),
  MENU_UP("Up", Group.MENU, key(KeyInput.KEY_UP), pad(PadButton.DPAD_UP),
      axis(PadAxis.LEFT_Y, false)),
  MENU_DOWN("Down", Group.MENU, key(KeyInput.KEY_DOWN), pad(PadButton.DPAD_DOWN),
      axis(PadAxis.LEFT_Y, true)),
  MENU_LEFT("Previous value", Group.MENU, key(KeyInput.KEY_LEFT), pad(PadButton.DPAD_LEFT),
      axis(PadAxis.LEFT_X, false)),
  MENU_RIGHT("Next value", Group.MENU, key(KeyInput.KEY_RIGHT), pad(PadButton.DPAD_RIGHT),
      axis(PadAxis.LEFT_X, true)),
  MENU_CONFIRM("Confirm", Group.MENU, key(KeyInput.KEY_RETURN), pad(PadButton.SOUTH)),
  MENU_BACK("Go back", Group.MENU, pad(PadButton.EAST)),
  MENU_CLICK("Menu click", Group.FIXED, new Binding.Mouse(MouseInput.BUTTON_LEFT)),
  MENU_CLICK_BACK("Menu right click", Group.FIXED, new Binding.Mouse(MouseInput.BUTTON_RIGHT));

  private static final Map<PlayerControl, GameAction> PLAYER_ACTIONS = Map.ofEntries(
      Map.entry(PlayerControl.FORWARD, FORWARD), Map.entry(PlayerControl.BACKWARD, BACKWARD),
      Map.entry(PlayerControl.LEFT, LEFT), Map.entry(PlayerControl.RIGHT, RIGHT),
      Map.entry(PlayerControl.SPRINT, SPRINT), Map.entry(PlayerControl.JUMP, JUMP),
      Map.entry(PlayerControl.TILT_CAMERA, TILT_CAMERA),
      Map.entry(PlayerControl.LOOK_LEFT, LOOK_LEFT),
      Map.entry(PlayerControl.LOOK_RIGHT, LOOK_RIGHT),
      Map.entry(PlayerControl.LOOK_UP, LOOK_UP), Map.entry(PlayerControl.LOOK_DOWN, LOOK_DOWN));

  private final String label;
  private final String group;
  private final List<Binding> defaults;

  GameAction(final String label, final String group, final Binding... defaults) {
    this.label = label;
    this.group = group;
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

  /** The action that plays this part of the player's controls. */
  public static GameAction forPlayer(final PlayerControl control) {
    return PLAYER_ACTIONS.get(control);
  }

  /** The groups the actions belong to; actions that cannot be rebound belong to none. */
  private static final class Group {
    private static final String PLAY = "Gameplay";
    private static final String MENU = "Menu";
    private static final String FIXED = "";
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
    return !Group.FIXED.equals(group);
  }

  @Override
  public String getGroup() {
    return group;
  }
}
