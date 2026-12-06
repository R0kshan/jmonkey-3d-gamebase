package org.project.r0kshan.climb;

import com.jme3.bullet.PhysicsSpace;
import com.jme3.bullet.collision.PhysicsRayTestResult;
import com.jme3.math.Vector3f;
import java.util.Comparator;
import java.util.Optional;

/**
 * Finds the surface of a climbing wall in front of the character, and the ground below it,
 * with physics rays.
 */
public final class WallFinder {

  // The hands grip about this high above the feet: the wall is probed there
  private static final float GRIP_HEIGHT = 1.2f;
  // The probe starts a little behind the chest, in case a bump pokes past it
  private static final float BACK_OFF = 0.3f;
  private static final float REACH = 0.9f;
  // Distance from the wall to the character's centre while climbing
  private static final float WALL_DISTANCE = 0.4f;
  // Surfaces steeper than this count as wall; rock faces lean a little either way
  private static final float STEEP = 0.6f;
  // Feet closer than this to something below are standing on it
  private static final float GROUND_REACH = 0.1f;
  private static final float GROUND_PROBE = 0.3f;

  private WallFinder() {
    // Static helpers only
  }

  /**
   * Looks for a climbing wall right in front of the character.
   *
   * @param space the physics space to probe
   * @param feet the character's feet, or where they would be after a move
   * @param facing the direction the character faces (only its horizontal part counts)
   * @return where to hold on, if a climbing wall is there
   */
  public static Optional<WallSpot> find(final PhysicsSpace space, final Vector3f feet,
      final Vector3f facing) {
    final Vector3f ahead = new Vector3f(facing.x, 0, facing.z).normalizeLocal();
    final Vector3f chest = feet.add(0, GRIP_HEIGHT, 0);
    final Vector3f start = chest.subtract(ahead.mult(BACK_OFF));
    final Vector3f end = chest.add(ahead.mult(REACH));
    return space.rayTest(start, end).stream()
        .filter(hit -> Climbable.isClimbingWall(hit.getCollisionObject()))
        .filter(hit -> Math.abs(hit.getHitNormalLocal().y) < STEEP)
        .min(Comparator.comparingDouble(PhysicsRayTestResult::getHitFraction))
        .map(hit -> {
          final Vector3f point = LedgeFinder.pointAlong(start, end, hit.getHitFraction());
          final Vector3f normal = hit.getHitNormalLocal();
          final Vector3f outward = new Vector3f(normal.x, 0, normal.z).normalizeLocal();
          // Triangle meshes can report the back face; the normal must face the character
          if (outward.dot(ahead) > 0) {
            outward.negateLocal();
          }
          final Vector3f spot = point.addLocal(outward.mult(WALL_DISTANCE))
              .subtractLocal(0, GRIP_HEIGHT, 0);
          return new WallSpot(spot.x, spot.y, spot.z, -outward.x, -outward.z);
        });
  }

  /**
   * Whether the feet are on, or just above, something to stand on.
   *
   * @param space the physics space to probe
   * @param feet the character's feet
   * @return true if the ground (or any object) is right below them
   */
  public static boolean isNearGround(final PhysicsSpace space, final Vector3f feet) {
    return !space.rayTest(feet.add(0, GROUND_PROBE, 0), feet.subtract(0, GROUND_REACH, 0))
        .isEmpty();
  }
}
