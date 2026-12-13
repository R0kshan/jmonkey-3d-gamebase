package org.project.r0kshan.input;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import lombok.extern.log4j.Log4j2;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWGamepadState;

/**
 * The gamepads connected to this computer, read through GLFW's standard gamepad mappings so that
 * every known make reports the same layout. Only for a game running in a window. Logs each
 * controller plugged in or out, and the ones it cannot read because their layout is unknown.
 */
@Log4j2
public class GlfwGamepads implements Gamepads {
  private Set<Integer> connected = Set.of();

  /** Creates the reader; GLFW must already be set up by the game's window. */
  public GlfwGamepads() {
    super();
    log.info("Reading controllers with GLFW {}", GLFW.glfwGetVersionString());
  }

  @Override
  public List<GamepadState> poll() {
    final Set<Integer> present = new TreeSet<>();
    final List<GamepadState> states = new ArrayList<>();
    try (GLFWGamepadState reading = GLFWGamepadState.calloc()) {
      for (int pad = GLFW.GLFW_JOYSTICK_1; pad <= GLFW.GLFW_JOYSTICK_LAST; pad++) {
        if (!GLFW.glfwJoystickPresent(pad)) {
          continue;
        }
        present.add(pad);
        if (GLFW.glfwJoystickIsGamepad(pad) && GLFW.glfwGetGamepadState(pad, reading)) {
          states.add(read(reading));
        }
      }
    }
    report(present);
    return states;
  }

  /** What the log says when a controller is plugged in, read or not. */
  /* default */ static String connection(final String name, final String guid,
      final boolean readable) {
    final String which = name + " (GUID " + guid + ")";
    return readable ? "Controller connected: " + which
        : "Controller connected but ignored, its button layout is unknown to GLFW: " + which;
  }

  private void report(final Set<Integer> present) {
    present.stream().filter(pad -> !connected.contains(pad)).forEach(pad -> log.info(connection(
        GLFW.glfwGetJoystickName(pad), GLFW.glfwGetJoystickGUID(pad),
        GLFW.glfwJoystickIsGamepad(pad))));
    connected.stream().filter(pad -> !present.contains(pad))
        .forEach(pad -> log.info("Controller {} disconnected", pad + 1));
    connected = present;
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
