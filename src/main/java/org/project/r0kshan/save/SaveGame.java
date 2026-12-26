package org.project.r0kshan.save;

import com.jme3.math.Vector3f;
import java.util.Set;

/**
 * Where the player stood, which collectibles they had picked up, by their index in the layout,
 * and the seed of the world they were in.
 */
public record SaveGame(float feetX, float feetY, float feetZ, float facingX, float facingZ,
    Set<Integer> collected, long world) {
  /** Copies the collected indices so the save cannot change afterwards. */
  public SaveGame {
    collected = Set.copyOf(collected);
  }

  /** Records a moment of play. */
  public static SaveGame from(final Vector3f feet, final Vector3f facing,
      final Set<Integer> collected, final long world) {
    return new SaveGame(feet.x, feet.y, feet.z, facing.x, facing.z, collected, world);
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
