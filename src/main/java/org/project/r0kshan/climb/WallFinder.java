package org.project.r0kshan.climb;

import com.jme3.bullet.PhysicsSpace;
import com.jme3.math.Vector3f;
import java.util.Optional;

/**
 * Finds the surface of a climbing wall in front of the character, and the ground below it, with
 * physics rays.
 */
public final class WallFinder {
  private static final float GRIP_HEIGHT = 1.2f;
  private static final float PROBE_BACK_OFF = 0.3f;
  private static final float PROBE_REACH = 0.9f;
  private static final float BODY_TO_WALL = 0.4f;
  private static final float MAX_WALL_NORMAL_Y = 0.6f;
  private static final float GROUND_REACH = 0.1f;
  private static final float GROUND_PROBE = 0.3f;

  private WallFinder() {
    // Intentionally empty
  }

  /** Looks for a climbing wall right in front of the character. */
  public static Optional<WallSpot> find(final PhysicsSpace space, final Vector3f feet,
      final Vector3f facing) {
    final Vector3f ahead = new Vector3f(facing.x, 0, facing.z).normalizeLocal();
    final Vector3f chest = feet.add(0, GRIP_HEIGHT, 0);
    final Vector3f start = chest.subtract(ahead.mult(PROBE_BACK_OFF));
    final Vector3f end = chest.add(ahead.mult(PROBE_REACH));
    return LedgeFinder.closest(space, start, end, Climbable::isClimbingWall,
        normal -> Math.abs(normal.y) < MAX_WALL_NORMAL_Y)
        .map(hit -> {
          final Vector3f point = LedgeFinder.pointAlong(start, end, hit.getHitFraction());
          final Vector3f outward = LedgeFinder.outwardNormal(hit.getHitNormalLocal(), ahead);
          final Vector3f spot = point.addLocal(outward.mult(BODY_TO_WALL))
              .subtractLocal(0, GRIP_HEIGHT, 0);
          return new WallSpot(spot.x, spot.y, spot.z, -outward.x, -outward.z);
        });
  }

  /** Whether the feet are on, or just above, something to stand on. */
  public static boolean isNearGround(final PhysicsSpace space, final Vector3f feet) {
    return !space.rayTest(feet.add(0, GROUND_PROBE, 0), feet.subtract(0, GROUND_REACH, 0))
        .isEmpty();
  }
}
