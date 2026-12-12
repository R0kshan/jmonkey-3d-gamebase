package org.project.r0kshan.input;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWGamepadState;

/**
 * The gamepads connected to this computer, read through GLFW's standard gamepad mappings so that
 * every known make reports the same layout. Only for a game running in a window.
 */
public class GlfwGamepads implements Gamepads {
  /** Creates the reader; GLFW must already be set up by the game's window. */
  public GlfwGamepads() {
    super();
    // GLFW is ready once the window exists
  }

  @Override
  public List<GamepadState> poll() {
    final List<GamepadState> states = new ArrayList<>();
    try (GLFWGamepadState reading = GLFWGamepadState.calloc()) {
      for (int pad = GLFW.GLFW_JOYSTICK_1; pad <= GLFW.GLFW_JOYSTICK_LAST; pad++) {
        if (GLFW.glfwJoystickIsGamepad(pad) && GLFW.glfwGetGamepadState(pad, reading)) {
          states.add(read(reading));
        }
      }
    }
    return states;
  }

  private static GamepadState read(final GLFWGamepadState reading) {
    final Set<PadButton> down = EnumSet.noneOf(PadButton.class);
    for (final PadButton button : PadButton.values()) {
      if (reading.buttons(button.ordinal()) == GLFW.GLFW_PRESS) {
        down.add(button);
      }
    }
    final Map<PadAxis, Float> axes = new EnumMap<>(PadAxis.class);
    for (final PadAxis axis : PadAxis.values()) {
      axes.put(axis, reading.axes(axis.ordinal()));
    }
    return GamepadState.with(down, axes);
  }
}
