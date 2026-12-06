package org.project.r0kshan.climb;

import com.jme3.bullet.collision.PhysicsCollisionObject;
import com.jme3.scene.Spatial;

/** Marks which objects the character may climb. */
public final class Climbable {
  private static final String USER_DATA_KEY = "climbable";
  private static final String LEDGES = "ledges";
  private static final String WALL = "wall";

  private Climbable() {
    // Intentionally empty
  }

  /** Makes a model's top edges grabbable. */
  public static void mark(final Spatial model) {
    model.setUserData(USER_DATA_KEY, LEDGES);
  }

  /** Makes a model a climbing wall: climbable all over its face, and by its top edges. */
  public static void markWall(final Spatial model) {
    model.setUserData(USER_DATA_KEY, WALL);
  }

  /** Whether a physics object's top edges can be grabbed. */
  public static boolean isClimbable(final PhysicsCollisionObject body) {
    return markOf(body) != null;
  }

  /** Whether a physics object can be climbed anywhere on its face. */
  public static boolean isClimbingWall(final PhysicsCollisionObject body) {
    return WALL.equals(markOf(body));
  }

  private static String markOf(final PhysicsCollisionObject body) {
    return body.getUserObject() instanceof Spatial model ? model.getUserData(USER_DATA_KEY)
        : null;
  }
}
