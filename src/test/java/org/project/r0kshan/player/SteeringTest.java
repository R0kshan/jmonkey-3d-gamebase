package org.project.r0kshan.player;

import junit.framework.TestCase;

public class SteeringTest extends TestCase {
  private static final float EPSILON = 1e-4f;

  public void testTurnTowardStopsAtTheTarget() {
    assertEquals(0.5f, Steering.turnToward(0.4f, 0.5f, 1f), EPSILON);
  }

  public void testTurnTowardIsLimitedByTheMaximumStep() {
    assertEquals(0.3f, Steering.turnToward(0f, 2f, 0.3f), EPSILON);
  }

  public void testTurnTowardGoesTheShortWayAcrossHalfATurn() {
    assertEquals(3.1f, Steering.turnToward(3.0f, -3.0f, 0.1f), EPSILON);
  }
}
