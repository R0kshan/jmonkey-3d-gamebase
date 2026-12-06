package org.project.r0kshan.climb;

import com.jme3.math.Vector3f;
import junit.framework.TestCase;

/**
 * Checks where a ledge puts the character, and when a ledge can be grabbed.
 */
public class LedgeTest extends TestCase {

  // Top at 3 m, wall face at z = 1, facing +Z (the character stands at z > 1)
  private final Ledge ledge = new Ledge(2f, 1f, 3f, 0f, 1f);

  public void testHangingPutsTheHandsOnTheEdge() {
    final Vector3f hang = ledge.hangPosition(Float.NEGATIVE_INFINITY);
    assertEquals(2f, hang.x, 1e-6f);
    assertEquals("feet 2 m below the top", 1f, hang.y, 1e-6f);
    assertEquals("just out from the wall", 1.3f, hang.z, 1e-6f);
  }

  public void testHangingNeverSinksBelowTheGround() {
    assertEquals(0f, new Ledge(0f, 0f, 1.6f, 0f, 1f).hangPosition(0f).y, 1e-6f);
  }

  public void testClimbingUpEndsStandingPastTheEdge() {
    assertEquals(new Vector3f(2f, 3f, 0.5f), ledge.standPosition());
  }

  public void testShimmyingFollowsTheWall() {
    // Facing -Z, the character's left is -X
    assertEquals(0f, new Vector3f(-1f, 1f, 1.3f)
        .distance(ledge.alongEdge(new Vector3f(0f, 1f, 1.3f), 1f)), 1e-6f);
  }

  public void testHangingFacesTheWall() {
    assertEquals(0f, new Vector3f(0f, 0f, -1f).distance(ledge.facing()), 1e-6f);
  }

  public void testReachDependsOnTheLedgeHeight() {
    assertEquals("a step", LedgeReach.NONE, LedgeReach.forHeight(0.3f));
    assertEquals("waist high", LedgeReach.CLIMB_ONTO, LedgeReach.forHeight(1.2f));
    assertEquals("head high", LedgeReach.GRAB, LedgeReach.forHeight(2f));
    assertEquals("out of reach", LedgeReach.NONE, LedgeReach.forHeight(2.5f));
  }

  public void testClimbPathRisesBeforeMovingOverTheEdge() {
    final Vector3f start = new Vector3f(0f, 0f, 1.3f);
    final Vector3f end = new Vector3f(0f, 2f, 0.5f);
    assertEquals(start, ClimbPath.position(start, end, 0f));
    final Vector3f early = ClimbPath.position(start, end, 0.4f);
    assertTrue("risen most of the way: " + early, early.y > 1.4f);
    assertEquals("not moved forward yet", 1.3f, early.z, 1e-6f);
    assertEquals(end, ClimbPath.position(start, end, 1f));
  }
}
