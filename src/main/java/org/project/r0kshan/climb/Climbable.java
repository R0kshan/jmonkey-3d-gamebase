package org.project.r0kshan.climb;

import com.jme3.bullet.collision.PhysicsCollisionObject;
import com.jme3.scene.Spatial;

/**
 * Marks which objects the character may climb. Objects with ledges can be grabbed by their top
 * edges; climbing walls can also be climbed anywhere on their face. The character runs into
 * anything unmarked as usual.
 */
public final class Climbable {

  private static final String USER_DATA_KEY = "climbable";
  private static final String LEDGES = "ledges";
  private static final String WALL = "wall";

  private Climbable() {
    // Static helpers only
  }

  /**
   * Makes a model's top edges grabbable. Its rigid body control links back to it, which is how
   * {@link #isClimbable(PhysicsCollisionObject)} finds the mark.
   *
   * @param model the model of a static object with a rigid body control
   */
  public static void mark(final Spatial model) {
    model.setUserData(USER_DATA_KEY, LEDGES);
  }

  /**
   * Makes a model a climbing wall: climbable all over its face, and by its top edges.
   *
   * @param model the model of a static object with a rigid body control
   */
  public static void markWall(final Spatial model) {
    model.setUserData(USER_DATA_KEY, WALL);
  }

  /**
   * Whether a physics object's top edges can be grabbed.
   *
   * @param body the object a ray hit
   * @return true for objects marked with ledges or as a climbing wall
   */
  public static boolean isClimbable(final PhysicsCollisionObject body) {
    return markOf(body) != null;
  }

  /**
   * Whether a physics object can be climbed anywhere on its face.
   *
   * @param body the object a ray hit
   * @return true for objects marked as a climbing wall
   */
  public static boolean isClimbingWall(final PhysicsCollisionObject body) {
    return WALL.equals(markOf(body));
  }

  private static String markOf(final PhysicsCollisionObject body) {
    return body.getUserObject() instanceof Spatial model ? model.getUserData(USER_DATA_KEY)
        : null;
  }
}
