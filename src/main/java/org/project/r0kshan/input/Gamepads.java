package org.project.r0kshan.input;

import java.util.List;

/** Where gamepad readings come from: the real gamepads, or none. */
@FunctionalInterface
public interface Gamepads {
  /** No gamepads at all. */
  Gamepads NONE = List::of;

  /** Reads every connected gamepad now. */
  List<GamepadState> poll();
}
