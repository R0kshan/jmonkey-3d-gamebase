package org.project.r0kshan.interactables;

import com.jme3.math.FastMath;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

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

  /** The indices, in a layout, of its collectibles: how saved games refer to them. */
  public static Set<Integer> collectibleIndices(final List<Placement> layout) {
    return IntStream.range(0, layout.size())
        .filter(index -> layout.get(index).type().getKind() == InteractableKind.COLLECTIBLE)
        .boxed().collect(Collectors.toUnmodifiableSet());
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
