package org.project.r0kshan.climb;

import com.jme3.bullet.PhysicsSpace;
import com.jme3.bullet.collision.PhysicsCollisionObject;
import com.jme3.bullet.collision.PhysicsRayTestResult;
import com.jme3.math.Vector3f;
import java.util.Comparator;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * Finds climbable ledges in front of the character with physics rays, the way action games
 * do: one ray down from above finds the top surface, one ray forward finds the wall below it.
 */
public final class LedgeFinder {

  // How far in front of the character's centre to look for the top: just past the capsule
  // (0.4 m), so a wall the character touches is found
  private static final float PROBE_DISTANCE = 0.65f;
  // The down ray starts this far above the highest reachable ledge
  private static final float PROBE_MARGIN = 0.2f;
  // The forward ray runs this far below the top, to hit the wall rather than the edge
  private static final float WALL_PROBE_DEPTH = 0.2f;
  private static final float WALL_PROBE_EXTRA = 0.15f;
  // Room needed above the top to stand: the character's height and a margin
  private static final float STAND_HEADROOM = 1.8f;
  // Surfaces flatter than this are tops; steeper than WALL_SLOPE are walls
  private static final float FLAT = 0.9f;
  private static final float WALL_SLOPE = 0.3f;
  private static final float SAME_HEIGHT = 0.1f;

  private LedgeFinder() {
    // Static helpers only
  }

  /**
   * Looks for a ledge right in front of the character, at any height it could reach.
   *
   * @param space the physics space to probe
   * @param feet the character's feet
   * @param facing the direction the character faces (only its horizontal part counts)
   * @return the ledge, if a climbable surface has one there
   */
  public static Optional<Ledge> find(final PhysicsSpace space, final Vector3f feet,
      final Vector3f facing) {
    final Vector3f ahead = new Vector3f(facing.x, 0, facing.z).normalizeLocal();
    final Vector3f probe = feet.add(ahead.mult(PROBE_DISTANCE));
    final Vector3f above = probe.add(0, LedgeReach.GRAB_MAX + PROBE_MARGIN, 0);
    return closest(space, above, probe, Climbable::isClimbable, normal -> normal.y > FLAT)
        .map(hit -> pointAlong(above, probe, hit.getHitFraction()))
        .flatMap(top -> findWall(space, feet, ahead, top.y));
  }

  /** The ledge's wall: a forward ray just under the top finds the face and its normal. */
  private static Optional<Ledge> findWall(final PhysicsSpace space, final Vector3f feet,
      final Vector3f ahead, final float top) {
    final Vector3f start = new Vector3f(feet.x, top - WALL_PROBE_DEPTH, feet.z);
    final Vector3f end = start.add(ahead.mult(PROBE_DISTANCE + WALL_PROBE_EXTRA));
    return closest(space, start, end, Climbable::isClimbable,
        normal -> Math.abs(normal.y) < WALL_SLOPE)
        .map(hit -> {
          final Vector3f wall = pointAlong(start, end, hit.getHitFraction());
          final Vector3f outward = outwardNormal(hit.getHitNormalLocal(), ahead);
          return new Ledge(wall.x, wall.z, top, outward.x, outward.z);
        });
  }

  /**
   * The same ledge further along, for shimmying; empty past its end.
   *
   * @param space the physics space to probe
   * @param ledge the ledge the character hangs from
   * @param feet where the feet would be after moving along it
   * @return the ledge there, at the same height
   */
  public static Optional<Ledge> along(final PhysicsSpace space, final Ledge ledge,
      final Vector3f feet) {
    return find(space, feet, ledge.facing())
        .filter(found -> Math.abs(found.top() - ledge.top()) < SAME_HEIGHT);
  }

  /**
   * Whether the character fits standing on top of the ledge: the top is flat where it would
   * stand, at the same height, with nothing above.
   *
   * @param space the physics space to probe
   * @param ledge the ledge to climb
   * @return true if there is room
   */
  public static boolean hasRoomOnTop(final PhysicsSpace space, final Ledge ledge) {
    final Vector3f stand = ledge.standPosition();
    final Vector3f above = stand.add(0, STAND_HEADROOM, 0);
    final Vector3f below = stand.subtract(0, PROBE_MARGIN, 0);
    // Any object counts here, climbable or not: a crate on top also blocks the way
    return space.rayTest(above, below).stream()
        .min(Comparator.comparingDouble(PhysicsRayTestResult::getHitFraction))
        .map(hit -> pointAlong(above, below, hit.getHitFraction()))
        .filter(hit -> Math.abs(hit.y - ledge.top()) < SAME_HEIGHT)
        .isPresent();
  }

  /** The ray's first hit on an accepted body and surface (judged by its normal). */
  /* default */ static Optional<PhysicsRayTestResult> closest(final PhysicsSpace space,
      final Vector3f start, final Vector3f end, final Predicate<PhysicsCollisionObject> body,
      final Predicate<Vector3f> surface) {
    return space.rayTest(start, end).stream()
        .filter(hit -> body.test(hit.getCollisionObject()))
        .filter(hit -> surface.test(hit.getHitNormalLocal()))
        .min(Comparator.comparingDouble(PhysicsRayTestResult::getHitFraction));
  }

  /** A wall's normal made horizontal, pointing back at a character looking ahead. */
  /* default */ static Vector3f outwardNormal(final Vector3f normal, final Vector3f ahead) {
    final Vector3f outward = new Vector3f(normal.x, 0, normal.z).normalizeLocal();
    // Triangle meshes can report the back face
    return outward.dot(ahead) > 0 ? outward.negateLocal() : outward;
  }

  /* default */ static Vector3f pointAlong(final Vector3f start, final Vector3f end,
      final float fraction) {
    return start.clone().interpolateLocal(end, fraction);
  }
}
