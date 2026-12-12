package org.project.r0kshan.input;

/**
 * The axes of a standard gamepad. Sticks go from -1 to 1 and rest at 0, with up negative; triggers
 * go from -1 at rest to 1 pressed.
 */
public enum PadAxis {
  LEFT_X("Left stick", "left", "right", false),
  LEFT_Y("Left stick", "up", "down", false),
  RIGHT_X("Right stick", "left", "right", false),
  RIGHT_Y("Right stick", "up", "down", false),
  LEFT_TRIGGER("LT", "", "", true),
  RIGHT_TRIGGER("RT", "", "", true);

  private final String control;
  private final String negativeName;
  private final String positiveName;
  private final boolean trigger;

  PadAxis(final String control, final String negativeName, final String positiveName,
      final boolean trigger) {
    this.control = control;
    this.negativeName = negativeName;
    this.positiveName = positiveName;
    this.trigger = trigger;
  }

  /** How one direction of the axis is shown to the player. */
  public String label(final boolean positive) {
    final String direction = positive ? positiveName : negativeName;
    return direction.isEmpty() ? control : control + " " + direction;
  }

  /** The reading of the axis when nobody touches it. */
  public float rest() {
    return trigger ? -1f : 0f;
  }

  /** How far the axis is pushed in this direction, from 0 at rest to 1. */
  public float reach(final float raw, final boolean positive) {
    final float travel = trigger ? (raw + 1f) / 2f : raw;
    final float signed = positive || trigger ? travel : -travel;
    return Math.clamp(signed, 0f, 1f);
  }
}
