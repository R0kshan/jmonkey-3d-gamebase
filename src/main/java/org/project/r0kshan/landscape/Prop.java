package org.project.r0kshan.landscape;

import com.jme3.math.Vector3f;

/**
 * One piece of scenery placed on the land: its kind, its model, where its base stands, its turn
 * and its size.
 */
public record Prop(Scenery kind, String model, float east, float height, float south, float yaw,
    float scale) {
  /** Where its base stands. */
  public Vector3f base() {
    return new Vector3f(east, height, south);
  }
}
