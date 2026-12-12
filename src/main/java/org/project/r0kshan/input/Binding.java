package org.project.r0kshan.input;

import com.jme3.input.KeyNames;
import com.jme3.input.MouseInput;
import java.util.function.IntFunction;

/**
 * Something the player presses: a key, a mouse button, a gamepad button, or one direction of a
 * gamepad axis. Written as a short code to be kept in the settings.
 */
public sealed interface Binding {
  /** Whether it is on a gamepad, rather than the keyboard or the mouse. */
  boolean isGamepad();

  /** The code that {@link #parse(String)} reads back. */
  String code();

  /** How it is shown to the player; key names come from the keyboard's own layout. */
  String label(IntFunction<String> keyNames);

  /** Reads a binding back from its code; throws {@link IllegalArgumentException} if unknown. */
  static Binding parse(final String code) {
    final String[] parts = code.split(":");
    try {
      return switch (parts[0]) {
        case Key.PREFIX -> new Key(Integer.parseInt(parts[1]));
        case Mouse.PREFIX -> new Mouse(Integer.parseInt(parts[1]));
        case Button.PREFIX -> new Button(PadButton.valueOf(parts[1]));
        case Axis.PREFIX -> new Axis(PadAxis.valueOf(parts[1]), "+".equals(parts[2]));
        default -> throw new IllegalArgumentException("unknown binding: " + code);
      };
    } catch (ArrayIndexOutOfBoundsException e) {
      throw new IllegalArgumentException("incomplete binding: " + code, e);
    }
  }

  /** A key of the keyboard, by jME key code. */
  record Key(int keyCode) implements Binding {
    private static final String PREFIX = "key";

    @Override
    public boolean isGamepad() {
      return false;
    }

    @Override
    public String code() {
      return PREFIX + ":" + keyCode;
    }

    @Override
    public String label(final IntFunction<String> keyNames) {
      final String name = keyNames.apply(keyCode);
      final boolean known = name != null && !name.isBlank() && !"Unknown".equals(name);
      return known ? capitalised(name) : KeyNames.getName(keyCode);
    }

    /** The name in capitals, character by character: layouts name letter keys in lower case. */
    private static String capitalised(final String name) {
      return name.codePoints().map(Character::toUpperCase).collect(StringBuilder::new,
          StringBuilder::appendCodePoint, StringBuilder::append).toString();
    }
  }

  /** A mouse button, by jME button index. */
  record Mouse(int button) implements Binding {
    private static final String PREFIX = "mouse";

    @Override
    public boolean isGamepad() {
      return false;
    }

    @Override
    public String code() {
      return PREFIX + ":" + button;
    }

    @Override
    public String label(final IntFunction<String> keyNames) {
      return switch (button) {
        case MouseInput.BUTTON_LEFT -> "Left mouse";
        case MouseInput.BUTTON_RIGHT -> "Right mouse";
        case MouseInput.BUTTON_MIDDLE -> "Middle mouse";
        default -> "Mouse " + (button + 1);
      };
    }
  }

  /** A gamepad button. */
  record Button(PadButton button) implements Binding {
    private static final String PREFIX = "pad";

    @Override
    public boolean isGamepad() {
      return true;
    }

    @Override
    public String code() {
      return PREFIX + ":" + button.name();
    }

    @Override
    public String label(final IntFunction<String> keyNames) {
      return button.getLabel();
    }
  }

  /** One direction of a gamepad axis. */
  record Axis(PadAxis axis, boolean positive) implements Binding {
    private static final String PREFIX = "axis";

    @Override
    public boolean isGamepad() {
      return true;
    }

    @Override
    public String code() {
      return PREFIX + ":" + axis.name() + ":" + (positive ? "+" : "-");
    }

    @Override
    public String label(final IntFunction<String> keyNames) {
      return axis.label(positive);
    }
  }
}
