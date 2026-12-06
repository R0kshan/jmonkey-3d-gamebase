package org.project.r0kshan.interactables;

import com.jme3.math.FastMath;
import java.util.Objects;

/**
 * Where one interactable goes, in metres: ground position, height of the interactable's bottom (0
 * rests it on the ground), and rotation around the vertical axis in radians.
 */
public record Placement(InteractableType type, float positionX, float baseHeight, float positionZ,
    float yaw) {

  /** Rejects a placement without a type. */
  public Placement {
    Objects.requireNonNull(type, "type");
  }

  /** An interactable resting on the ground, unrotated. */
  public static Placement place(final InteractableType type, final float positionX,
      final float positionZ) {
    return new Placement(type, positionX, 0f, positionZ, 0f);
  }

  /**
   * The same placement with the bottom of the interactable at another height, to stack
   * interactables or put them on top of others.
   */
  public Placement raisedTo(final float height) {
    return new Placement(type, positionX, height, positionZ, yaw);
  }

  /** The same placement with another rotation around the vertical axis. */
  public Placement turnedTo(final float degrees) {
    return new Placement(type, positionX, baseHeight, positionZ,
        degrees * FastMath.DEG_TO_RAD);
  }
}
