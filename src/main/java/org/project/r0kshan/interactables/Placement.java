package org.project.r0kshan.interactables;

import com.jme3.math.FastMath;
import java.util.Objects;

/**
 * Where one interactable goes, in metres: ground position, height of the interactable's bottom (0
 * rests it on the ground), and rotation around the vertical axis in radians.
 */
public record Placement(InteractableType type, float positionX, float baseHeight, float positionZ,
    float yaw) {

  /**
   * Checks that the interactable type is set.
   */
  public Placement {
    Objects.requireNonNull(type, "type");
  }

  /**
   * An interactable resting on the ground, unrotated.
   *
   * @param type the interactable to place
   * @param positionX position along the X axis
   * @param positionZ position along the Z axis
   * @return the placement
   */
  public static Placement place(final InteractableType type, final float positionX,
      final float positionZ) {
    return new Placement(type, positionX, 0f, positionZ, 0f);
  }

  /**
   * The same placement with the bottom of the interactable at another height, to stack
   * interactables or put them on top of others.
   *
   * @param height height of the bottom of the interactable
   * @return a new placement
   */
  public Placement raisedTo(final float height) {
    return new Placement(type, positionX, height, positionZ, yaw);
  }

  /**
   * The same placement with another rotation around the vertical axis.
   *
   * @param degrees rotation in degrees, counter-clockwise seen from above
   * @return a new placement
   */
  public Placement turnedTo(final float degrees) {
    return new Placement(type, positionX, baseHeight, positionZ,
        degrees * FastMath.DEG_TO_RAD);
  }
}
