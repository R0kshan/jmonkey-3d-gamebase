package org.project.r0kshan.input;

/**
 * The buttons of a standard gamepad, whatever the make: GLFW maps every known gamepad to this
 * layout. Face buttons are named by position and labelled as on an Xbox controller, so SOUTH is A
 * (cross on a PlayStation controller).
 */
public enum PadButton {
  SOUTH("A"),
  EAST("B"),
  WEST("X"),
  NORTH("Y"),
  LEFT_BUMPER("LB"),
  RIGHT_BUMPER("RB"),
  BACK("Back"),
  START("Start"),
  GUIDE("Guide"),
  LEFT_STICK("L3"),
  RIGHT_STICK("R3"),
  DPAD_UP("D-pad up"),
  DPAD_RIGHT("D-pad right"),
  DPAD_DOWN("D-pad down"),
  DPAD_LEFT("D-pad left");

  private final String label;

  PadButton(final String label) {
    this.label = label;
  }

  /** How the button is shown to the player. */
  public String getLabel() {
    return label;
  }
}
