package org.project.r0kshan.input;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/** What one gamepad's buttons and axes read at one moment. */
public final class GamepadState {
  /** A gamepad with nothing pressed. */
  public static final GamepadState IDLE = with(Set.of(), Map.of());

  private final Set<PadButton> down;
  private final Map<PadAxis, Float> axes;

  private GamepadState(final Set<PadButton> down, final Map<PadAxis, Float> axes) {
    this.down = down;
    this.axes = axes;
  }

  /** A reading with these buttons held and these axes moved; other axes rest. */
  public static GamepadState with(final Set<PadButton> down, final Map<PadAxis, Float> axes) {
    final Set<PadButton> buttons = EnumSet.noneOf(PadButton.class);
    buttons.addAll(down);
    final Map<PadAxis, Float> moved = new EnumMap<>(PadAxis.class);
    for (final PadAxis axis : PadAxis.values()) {
      moved.put(axis, axes.getOrDefault(axis, axis.rest()));
    }
    return new GamepadState(buttons, moved);
  }

  /** Whether the button is held. */
  public boolean isDown(final PadButton button) {
    return down.contains(button);
  }

  /** How far the axis is pushed in this direction, from 0 at rest to 1. */
  public float reach(final PadAxis axis, final boolean positive) {
    return axis.reach(axes.get(axis), positive);
  }
}
