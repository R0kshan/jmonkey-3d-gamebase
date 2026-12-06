package org.project.r0kshan.climb;

import com.jme3.bullet.collision.PhysicsCollisionObject;
import com.jme3.scene.Spatial;

/**
 * Marks which objects the character may climb. Only marked objects have ledges: the
 * character runs into anything else as usual.
 */
public final class Climbable {

  private static final String USER_DATA_KEY = "climbable";

  private Climbable() {
    // Static helpers only
  }

  /**
   * Makes a model climbable. Its rigid body control links back to it, which is how
   * {@link #isClimbable(PhysicsCollisionObject)} finds the mark.
   *
   * @param model the model of a static object with a rigid body control
   */
  public static void mark(final Spatial model) {
    model.setUserData(USER_DATA_KEY, Boolean.TRUE);
  }

  /**
   * Whether a physics object belongs to a model marked climbable.
   *
   * @param body the object a ray hit
   * @return true if its model was marked
   */
  public static boolean isClimbable(final PhysicsCollisionObject body) {
    return body.getUserObject() instanceof Spatial model
        && Boolean.TRUE.equals(model.getUserData(USER_DATA_KEY));
  }
}
