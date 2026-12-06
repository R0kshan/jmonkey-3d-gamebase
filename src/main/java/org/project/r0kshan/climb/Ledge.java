package org.project.r0kshan.climb;

import com.jme3.math.Vector3f;

/**
 * The top edge of a climbable surface: a point (edgeX, edgeZ) on the wall face level with the
 * character, the height of the top, and the wall's horizontal outward normal (normalX, normalZ),
 * which points towards the character.
 */
public record Ledge(float edgeX, float edgeZ, float top, float normalX, float normalZ) {
  private static final float HANDS_ABOVE_FEET = 2.0f;
  private static final float BODY_TO_WALL = 0.3f;
  private static final float STAND_PAST_EDGE = 0.5f;

  /** The wall's outward normal, horizontal and of unit length. */
  public Vector3f normal() {
    return new Vector3f(normalX, 0, normalZ);
  }

  /** The direction to face while hanging: into the wall. */
  public Vector3f facing() {
    return normal().negateLocal();
  }

  /** Where the character's feet go to hang from this ledge. */
  public Vector3f hangPosition(final float lowestFeet) {
    return new Vector3f(edgeX + normalX * BODY_TO_WALL,
        Math.max(top - HANDS_ABOVE_FEET, lowestFeet), edgeZ + normalZ * BODY_TO_WALL);
  }

  /** A position moved along the edge, as when shimmying. */
  public Vector3f alongEdge(final Vector3f position, final float distance) {
    return position.add(Vector3f.UNIT_Y.cross(facing()).multLocal(distance));
  }

  /** Where the character's feet go standing on top, after climbing up. */
  public Vector3f standPosition() {
    return new Vector3f(edgeX - normalX * STAND_PAST_EDGE, top, edgeZ - normalZ * STAND_PAST_EDGE);
  }
}
