package org.project.r0kshan.input;

import com.jme3.input.KeyInput;
import com.jme3.input.MouseInput;
import java.util.List;

/** A small game's actions, to show the input layer works with any game. */
public enum TestAction implements ControlAction {
  JUMP(true, "Play", new Binding.Key(KeyInput.KEY_SPACE), new Binding.Button(PadButton.SOUTH)),
  FIRE(true, "Play", new Binding.Mouse(MouseInput.BUTTON_LEFT),
      new Binding.Axis(PadAxis.RIGHT_TRIGGER, true)),
  WALK(true, "Play", new Binding.Key(KeyInput.KEY_W), new Binding.Axis(PadAxis.LEFT_Y, false)),
  MENU(false, "Play", new Binding.Key(KeyInput.KEY_ESCAPE),
      new Binding.Button(PadButton.START)),
  CHOOSE(true, "Menu", new Binding.Key(KeyInput.KEY_RETURN),
      new Binding.Button(PadButton.SOUTH));

  private final boolean rebindable;
  private final String group;
  private final List<Binding> defaults;

  TestAction(final boolean rebindable, final String group, final Binding... defaults) {
    this.rebindable = rebindable;
    this.group = group;
    this.defaults = List.of(defaults);
  }

  @Override
  public String getLabel() {
    return name().charAt(0) + name().substring(1).toLowerCase(java.util.Locale.ROOT);
  }

  @Override
  public List<Binding> getDefaults() {
    return defaults;
  }

  @Override
  public boolean isRebindable() {
    return rebindable;
  }

  @Override
  public String getGroup() {
    return group;
  }
}
