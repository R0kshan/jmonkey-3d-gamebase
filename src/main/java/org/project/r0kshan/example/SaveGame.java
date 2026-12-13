package org.project.r0kshan.example;

import com.jme3.math.Vector3f;
import java.util.Set;

/**
 * Where the player stood and which collectibles they had picked up, by their index in the layout.
 */
public record SaveGame(float feetX, float feetY, float feetZ, float facingX, float facingZ,
    Set<Integer> collected) {
  /** Copies the collected indices so the save cannot change afterwards. */
  public SaveGame {
    collected = Set.copyOf(collected);
  }

  /** Records a moment of play. */
  public static SaveGame from(final Vector3f feet, final Vector3f facing,
      final Set<Integer> collected) {
    return new SaveGame(feet.x, feet.y, feet.z, facing.x, facing.z, collected);
  }

  /** The player's feet. */
  public Vector3f feet() {
    return new Vector3f(feetX, feetY, feetZ);
  }

  /** The direction the player faced, level with the ground. */
  public Vector3f facing() {
    return new Vector3f(facingX, 0, facingZ);
  }
}
