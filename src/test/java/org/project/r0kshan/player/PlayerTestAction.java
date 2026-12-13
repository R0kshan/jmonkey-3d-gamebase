package org.project.r0kshan.player;

import com.jme3.input.MouseInput;
import java.util.List;
import org.project.r0kshan.input.Binding;
import org.project.r0kshan.input.ControlAction;
import org.project.r0kshan.input.PadAxis;
import org.project.r0kshan.input.PadButton;

/** A game's actions named after the player's controls, on the usual gamepad layout. */
public enum PlayerTestAction implements ControlAction {
  FORWARD(new Binding.Axis(PadAxis.LEFT_Y, false)),
  BACKWARD(new Binding.Axis(PadAxis.LEFT_Y, true)),
  LEFT(new Binding.Axis(PadAxis.LEFT_X, false)),
  RIGHT(new Binding.Axis(PadAxis.LEFT_X, true)),
  SPRINT(new Binding.Button(PadButton.LEFT_STICK)),
  JUMP(new Binding.Button(PadButton.SOUTH)),
  TILT_CAMERA(new Binding.Mouse(MouseInput.BUTTON_LEFT)),
  LOOK_LEFT(new Binding.Axis(PadAxis.RIGHT_X, false)),
  LOOK_RIGHT(new Binding.Axis(PadAxis.RIGHT_X, true)),
  LOOK_UP(new Binding.Axis(PadAxis.RIGHT_Y, false)),
  LOOK_DOWN(new Binding.Axis(PadAxis.RIGHT_Y, true));

  private final List<Binding> defaults;

  PlayerTestAction(final Binding binding) {
    this.defaults = List.of(binding);
  }

  /** The action of the same name as this part of the player's controls. */
  public static PlayerTestAction forPlayer(final PlayerControl control) {
    return valueOf(control.name());
  }

  @Override
  public String getLabel() {
    return name();
  }

  @Override
  public List<Binding> getDefaults() {
    return defaults;
  }

  @Override
  public boolean isRebindable() {
    return true;
  }

  @Override
  public String getGroup() {
    return "Play";
  }
}
