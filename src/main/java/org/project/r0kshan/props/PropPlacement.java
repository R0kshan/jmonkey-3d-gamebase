package org.project.r0kshan.props;

import com.jme3.math.FastMath;
import java.util.Objects;

/**
 * Where one prop goes, in metres: ground position, height of the prop's bottom (0 rests it on
 * the ground), and rotation around the vertical axis in radians.
 */
public record PropPlacement(PropType type, float positionX, float baseHeight, float positionZ,
    float yaw) {

  /**
   * Checks that the prop type is set.
   */
  public PropPlacement {
    Objects.requireNonNull(type, "type");
  }

  /**
   * A prop resting on the ground, unrotated.
   *
   * @param type the prop to place
   * @param positionX position along the X axis
   * @param positionZ position along the Z axis
   * @return the placement
   */
  public static PropPlacement place(final PropType type, final float positionX,
      final float positionZ) {
    return new PropPlacement(type, positionX, 0f, positionZ, 0f);
  }

  /**
   * The same placement with the bottom of the prop at another height, to stack props or put
   * them on top of others.
   *
   * @param height height of the bottom of the prop
   * @return a new placement
   */
  public PropPlacement raisedTo(final float height) {
    return new PropPlacement(type, positionX, height, positionZ, yaw);
  }

  /**
   * The same placement with another rotation around the vertical axis.
   *
   * @param degrees rotation in degrees, counter-clockwise seen from above
   * @return a new placement
   */
  public PropPlacement turnedTo(final float degrees) {
    return new PropPlacement(type, positionX, baseHeight, positionZ,
        degrees * FastMath.DEG_TO_RAD);
  }
}
