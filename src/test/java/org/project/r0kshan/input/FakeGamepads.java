package org.project.r0kshan.input;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** One pretend gamepad whose buttons and axes tests set. */
public class FakeGamepads implements Gamepads {
  private final Set<PadButton> down = EnumSet.noneOf(PadButton.class);
  private final Map<PadAxis, Float> axes = new EnumMap<>(PadAxis.class);
  private boolean connected = true;

  /** Holds this button down. */
  public void press(final PadButton button) {
    down.add(button);
  }

  /** Lets go of this button. */
  public void release(final PadButton button) {
    down.remove(button);
  }

  /** Moves an axis to this reading. */
  public void push(final PadAxis axis, final float reading) {
    axes.put(axis, reading);
  }

  /** Unplugs or plugs the gamepad back. */
  public void setConnected(final boolean connected) {
    this.connected = connected;
  }

  @Override
  public List<GamepadState> poll() {
    return connected ? List.of(GamepadState.with(down, axes)) : List.of();
  }
}
