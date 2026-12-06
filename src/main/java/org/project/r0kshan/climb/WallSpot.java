package org.project.r0kshan.climb;

import com.jme3.math.Vector3f;

/**
 * Where the character holds on to a climbing wall: its feet, and the horizontal direction it faces,
 * into the wall (facingX, facingZ).
 */
public record WallSpot(float feetX, float feetY, float feetZ, float facingX, float facingZ) {
  /** The character's feet. */
  public Vector3f feet() {
    return new Vector3f(feetX, feetY, feetZ);
  }

  /** The direction to face: into the wall, horizontal, of unit length. */
  public Vector3f facing() {
    return new Vector3f(facingX, 0, facingZ);
  }
}
