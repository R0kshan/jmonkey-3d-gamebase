package org.project.r0kshan.interaction;

import com.jme3.math.Vector3f;

/** Who interacts: where they stand and which way they face, level with the ground. */
public record Interaction(Vector3f from, Vector3f facing) {
  /** Copies the vectors so the interaction cannot change afterwards. */
  public Interaction {
    from = from.clone();
    facing = facing.clone();
  }

  @Override
  public Vector3f from() {
    return from.clone();
  }

  @Override
  public Vector3f facing() {
    return facing.clone();
  }
}
