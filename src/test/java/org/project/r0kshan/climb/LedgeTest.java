package org.project.r0kshan.climb;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.jme3.math.Vector3f;
import org.junit.jupiter.api.Test;

/** Checks where a ledge puts the character, and when a ledge can be grabbed. */
public class LedgeTest {
  private final Ledge ledge = new Ledge(2f, 1f, 3f, 0f, 1f);

  @Test
  public void testHangingPutsTheHandsOnTheEdge() {
    final Vector3f hang = ledge.hangPosition(Float.NEGATIVE_INFINITY);
    assertEquals(2f, hang.x, 1e-6f);
    assertEquals(1f, hang.y, 1e-6f, "feet 2 m below the top");
    assertEquals(1.3f, hang.z, 1e-6f, "just out from the wall");
  }

  @Test
  public void testHangingNeverSinksBelowTheGround() {
    assertEquals(0f, new Ledge(0f, 0f, 1.6f, 0f, 1f).hangPosition(0f).y, 1e-6f);
  }

  @Test
  public void testClimbingUpEndsStandingPastTheEdge() {
    assertEquals(new Vector3f(2f, 3f, 0.5f), ledge.standPosition());
  }

  @Test
  public void testShimmyingFollowsTheWall() {
    assertEquals(0f, new Vector3f(-1f, 1f, 1.3f)
        .distance(ledge.alongEdge(new Vector3f(0f, 1f, 1.3f), 1f)), 1e-6f);
  }

  @Test
  public void testHangingFacesTheWall() {
    assertEquals(0f, new Vector3f(0f, 0f, -1f).distance(ledge.facing()), 1e-6f);
  }

  @Test
  public void testReachDependsOnTheLedgeHeight() {
    assertEquals(LedgeReach.NONE, LedgeReach.forHeight(0.3f), "a step");
    assertEquals(LedgeReach.CLIMB_ONTO, LedgeReach.forHeight(1.2f), "waist high");
    assertEquals(LedgeReach.GRAB, LedgeReach.forHeight(2f), "head high");
    assertEquals(LedgeReach.NONE, LedgeReach.forHeight(2.5f), "out of reach");
  }

  @Test
  public void testClimbPathRisesBeforeMovingOverTheEdge() {
    final Vector3f start = new Vector3f(0f, 0f, 1.3f);
    final Vector3f end = new Vector3f(0f, 2f, 0.5f);
    assertEquals(start, ClimbPath.position(start, end, 0f));
    final Vector3f early = ClimbPath.position(start, end, 0.4f);
    assertTrue(early.y > 1.4f, "risen most of the way: " + early);
    assertEquals(1.3f, early.z, 1e-6f, "not moved forward yet");
    assertEquals(end, ClimbPath.position(start, end, 1f));
  }
}
