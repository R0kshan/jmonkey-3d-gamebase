package org.project.r0kshan.climb;

import junit.framework.TestCase;

public class ClimbSettingsTest extends TestCase {
  private final ClimbSettings tall = new ClimbSettings(1f, 1f, 1f, 1f, 0.6f, 1.8f, 3f);

  public void testBelowTheStepHeightIsAStep() {
    assertEquals(LedgeReach.NONE, tall.reachFor(0.5f));
  }

  public void testUpToTheClimbOntoHeightIsClimbedOnto() {
    assertEquals(LedgeReach.CLIMB_ONTO, tall.reachFor(1.8f));
  }

  public void testUpToTheGrabHeightIsGrabbed() {
    assertEquals(LedgeReach.GRAB, tall.reachFor(2.9f));
  }

  public void testAboveTheGrabHeightIsOutOfReach() {
    assertEquals(LedgeReach.NONE, tall.reachFor(3.1f));
  }
}
