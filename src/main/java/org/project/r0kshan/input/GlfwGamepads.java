package org.project.r0kshan.input;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import lombok.extern.log4j.Log4j2;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWGamepadState;
import org.lwjgl.system.MemoryUtil;

/**
 * The gamepads connected to this computer, read through GLFW's standard gamepad mappings so that
 * every known make reports the same layout. Only for a game running in a window. Adds the
 * community layouts to GLFW's own, gives a controller on unknown firmware the layout of the same
 * model on the closest firmware, and logs each controller plugged in or out.
 */
@Log4j2
public class GlfwGamepads implements Gamepads {
  private final ControllerMappings mappings =
      ControllerMappings.bundled(ControllerMappings.currentPlatform());
  private Set<Integer> connected = Set.of();

  /** Creates the reader; GLFW must already be set up by the game's window. */
  public GlfwGamepads() {
    super();
    addLayouts(mappings.allLayouts());
    log.info("Reading controllers with GLFW {}, {} more layouts for this platform",
        GLFW.glfwGetVersionString(), mappings.size());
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
    present.stream().filter(pad -> !connected.contains(pad)).forEach(this::connect);
    connected.stream().filter(pad -> !present.contains(pad))
        .forEach(pad -> log.info("Controller {} disconnected", pad + 1));
    connected = present;
  }

  private void connect(final int pad) {
    final String name = GLFW.glfwGetJoystickName(pad);
    final String guid = Objects.requireNonNullElse(GLFW.glfwGetJoystickGUID(pad), "");
    if (!GLFW.glfwJoystickIsGamepad(pad)) {
      mappings.closestTo(guid).ifPresent(layout -> {
        addLayouts(layout);
        log.info("No layout for the firmware of {}, using the closest one: {}", name, layout);
      });
    }
    log.info(connection(name, guid, GLFW.glfwJoystickIsGamepad(pad)));
  }

  private static void addLayouts(final String layouts) {
    final ByteBuffer text = MemoryUtil.memUTF8(layouts);
    try {
      GLFW.glfwUpdateGamepadMappings(text);
    } finally {
      MemoryUtil.memFree(text);
    }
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
