package org.project.r0kshan.climb;

import com.jme3.bullet.PhysicsSpace;
import com.jme3.bullet.collision.PhysicsCollisionObject;
import com.jme3.bullet.collision.PhysicsRayTestResult;
import com.jme3.math.Vector3f;
import java.util.Comparator;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * Finds climbable ledges in front of the character with physics rays, the way action games do: one
 * ray down from above finds the top surface, one ray forward finds the wall below it.
 */
public final class LedgeFinder {
  private static final float TOP_PROBE_AHEAD = 0.65f;
  private static final float PROBE_MARGIN = 0.2f;
  private static final float WALL_PROBE_BELOW = 0.2f;
  private static final float WALL_PROBE_EXTRA = 0.15f;
  private static final float STAND_HEADROOM = 1.8f;
  private static final float MIN_TOP_NORMAL_Y = 0.9f;
  private static final float MAX_WALL_NORMAL_Y = 0.3f;
  private static final float SAME_HEIGHT = 0.1f;

  private LedgeFinder() {
    // Intentionally empty
  }

  /** Looks for a ledge right in front of the character, at any height it could reach. */
  public static Optional<Ledge> find(final PhysicsSpace space, final Vector3f feet,
      final Vector3f facing, final float grabHeight) {
    final Vector3f ahead = new Vector3f(facing.x, 0, facing.z).normalizeLocal();
    final Vector3f probe = feet.add(ahead.mult(TOP_PROBE_AHEAD));
    final Vector3f above = probe.add(0, grabHeight + PROBE_MARGIN, 0);
    return closest(space, above, probe, Climbable::isClimbable,
        normal -> normal.y > MIN_TOP_NORMAL_Y)
        .map(hit -> pointAlong(above, probe, hit.getHitFraction()))
        .flatMap(top -> findWall(space, feet, ahead, top.y));
  }

  private static Optional<Ledge> findWall(final PhysicsSpace space, final Vector3f feet,
      final Vector3f ahead, final float top) {
    final Vector3f start = new Vector3f(feet.x, top - WALL_PROBE_BELOW, feet.z);
    final Vector3f end = start.add(ahead.mult(TOP_PROBE_AHEAD + WALL_PROBE_EXTRA));
    return closest(space, start, end, Climbable::isClimbable,
        normal -> Math.abs(normal.y) < MAX_WALL_NORMAL_Y)
        .map(hit -> {
          final Vector3f wall = pointAlong(start, end, hit.getHitFraction());
          final Vector3f outward = outwardNormal(hit.getHitNormalLocal(), ahead);
          return new Ledge(wall.x, wall.z, top, outward.x, outward.z);
        });
  }

  /** The same ledge further along, for shimmying; empty past its end. */
  public static Optional<Ledge> along(final PhysicsSpace space, final Ledge ledge,
      final Vector3f feet) {
    return find(space, feet, ledge.facing(), ledge.top() - feet.y + SAME_HEIGHT)
        .filter(found -> Math.abs(found.top() - ledge.top()) < SAME_HEIGHT);
  }

  /**
   * Whether the character fits standing on top of the ledge: the top is flat where it would stand,
   * at the same height, with nothing above.
   */
  public static boolean hasRoomOnTop(final PhysicsSpace space, final Ledge ledge) {
    final Vector3f stand = ledge.standPosition();
    final Vector3f above = stand.add(0, STAND_HEADROOM, 0);
    final Vector3f below = stand.subtract(0, PROBE_MARGIN, 0);
    return space.rayTest(above, below).stream()
        .min(Comparator.comparingDouble(PhysicsRayTestResult::getHitFraction))
        .map(hit -> pointAlong(above, below, hit.getHitFraction()))
        .filter(hit -> Math.abs(hit.y - ledge.top()) < SAME_HEIGHT)
        .isPresent();
  }

  /* default */ static Optional<PhysicsRayTestResult> closest(final PhysicsSpace space,
      final Vector3f start, final Vector3f end, final Predicate<PhysicsCollisionObject> body,
      final Predicate<Vector3f> surface) {
    return space.rayTest(start, end).stream()
        .filter(hit -> body.test(hit.getCollisionObject()))
        .filter(hit -> surface.test(hit.getHitNormalLocal()))
        .min(Comparator.comparingDouble(PhysicsRayTestResult::getHitFraction));
  }

  /* default */ static Vector3f outwardNormal(final Vector3f normal, final Vector3f ahead) {
    final Vector3f outward = new Vector3f(normal.x, 0, normal.z).normalizeLocal();
    return outward.dot(ahead) > 0 ? outward.negateLocal() : outward;
  }

  /* default */ static Vector3f pointAlong(final Vector3f start, final Vector3f end,
      final float fraction) {
    return start.clone().interpolateLocal(end, fraction);
  }
}
