package org.project.r0kshan.input;

import java.util.ArrayList;
import java.util.List;

/** How far a binding is pushed, and which gamepad inputs were just pressed, from readings. */
final class GamepadReadings {
  private GamepadReadings() {
  }

  /** How far the binding is pushed, from 0 to 1, by the held keys and these gamepad readings. */
  /* default */ static float reach(final Binding binding, final RawButtons buttons,
      final List<GamepadState> pads) {
    return switch (binding) {
      case Binding.Key key -> buttons.isDown(key) ? 1f : 0f;
      case Binding.Mouse mouse -> buttons.isDown(mouse) ? 1f : 0f;
      case Binding.Button button -> pads.stream().anyMatch(pad -> pad.isDown(button.button()))
          ? 1f : 0f;
      case Binding.Axis axis -> (float) pads.stream()
          .mapToDouble(pad -> pad.reach(axis.axis(), axis.positive())).max().orElse(0);
    };
  }

  /** The gamepad buttons and stick or trigger directions pressed past halfway since the last. */
  /* default */ static List<Binding> presses(final RawButtons buttons,
      final List<GamepadState> now, final List<GamepadState> before) {
    final List<Binding> candidates = new ArrayList<>();
    for (final PadButton button : PadButton.values()) {
      candidates.add(new Binding.Button(button));
    }
    for (final PadAxis axis : PadAxis.values()) {
      candidates.add(new Binding.Axis(axis, true));
      candidates.add(new Binding.Axis(axis, false));
    }
    return candidates.stream()
        .filter(binding -> reach(binding, buttons, now) >= Controls.PRESS_REACH
            && reach(binding, buttons, before) < Controls.PRESS_REACH)
        .toList();
  }
}
