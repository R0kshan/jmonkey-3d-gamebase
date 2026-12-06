package org.project.r0kshan.climb;

import com.jme3.math.Vector3f;

/**
 * The top edge of a climbable surface: a point (edgeX, edgeZ) on the wall face level with the
 * character, the height of the top, and the wall's horizontal outward normal (normalX,
 * normalZ), which points towards the character.
 */
public record Ledge(float edgeX, float edgeZ, float top, float normalX, float normalZ) {

  // Feet below the edge while hanging: the hands, arms stretched up, are on the edge
  private static final float HANG_DROP = 2.0f;
  // Distance from the wall to the character's centre while hanging: the body's half-depth
  private static final float HANG_DISTANCE = 0.3f;
  // How far past the edge the character stands after climbing up: clear of the edge
  private static final float STAND_DEPTH = 0.5f;

  /**
   * The wall's outward normal, horizontal and of unit length.
   *
   * @return a new vector
   */
  public Vector3f normal() {
    return new Vector3f(normalX, 0, normalZ);
  }

  /**
   * The direction to face while hanging: into the wall.
   *
   * @return a new vector
   */
  public Vector3f facing() {
    return normal().negateLocal();
  }

  /**
   * Where the character's feet go to hang from this ledge.
   *
   * @param lowestFeet the feet never go lower than this, so a ledge grabbed from the ground
   *     does not sink the character into it
   * @return a new vector
   */
  public Vector3f hangPosition(final float lowestFeet) {
    return new Vector3f(edgeX + normalX * HANG_DISTANCE,
        Math.max(top - HANG_DROP, lowestFeet), edgeZ + normalZ * HANG_DISTANCE);
  }

  /**
   * A position moved along the edge, as when shimmying.
   *
   * @param position where to start
   * @param distance metres to move: positive to the character's left as it faces the wall
   * @return a new vector
   */
  public Vector3f alongEdge(final Vector3f position, final float distance) {
    // Facing the wall, the character's left is up crossed with its facing
    return position.add(Vector3f.UNIT_Y.cross(facing()).multLocal(distance));
  }

  /**
   * Where the character's feet go standing on top, after climbing up.
   *
   * @return a new vector
   */
  public Vector3f standPosition() {
    return new Vector3f(edgeX - normalX * STAND_DEPTH, top, edgeZ - normalZ * STAND_DEPTH);
  }
}
