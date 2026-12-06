package org.project.r0kshan.interactables;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import junit.framework.TestCase;

/**
 * Checks the test course: it uses every interactable, stays on the ground and leaves the spawn
 * clear.
 */
public class InteractableLayoutTest extends TestCase {

  // The grass ground is 100 m wide, centred on the origin; keep a margin from its edge
  private static final float GROUND_LIMIT = 45f;
  // The character spawns at the origin; nothing may start on top of it
  private static final float SPAWN_CLEARANCE = 2f;

  private final List<Placement> layout = InteractableLayout.testArea();

  public void testEveryInteractableTypeIsPlacedAtLeastOnce() {
    final Set<InteractableType> missing = EnumSet.allOf(InteractableType.class);
    layout.forEach(placement -> missing.remove(placement.type()));
    assertTrue("Never placed: " + missing, missing.isEmpty());
  }

  public void testPropsStayOnTheGround() {
    for (final Placement placement : layout) {
      assertTrue(placement + " x", Math.abs(placement.positionX()) < GROUND_LIMIT);
      assertTrue(placement + " z", Math.abs(placement.positionZ()) < GROUND_LIMIT);
      assertTrue(placement + " height", placement.baseHeight() >= 0);
    }
  }

  public void testSpawnPointIsClear() {
    for (final Placement placement : layout) {
      final double distance = Math.hypot(placement.positionX(), placement.positionZ());
      assertTrue(placement + " is " + distance + " m from the spawn",
          distance > SPAWN_CLEARANCE);
    }
  }

  public void testPlacementHelpersKeepTheOtherValues() {
    final Placement placement = Placement.place(InteractableType.CRATE, 1f, 2f)
        .raisedTo(3f)
        .turnedTo(180f);
    assertEquals(new Placement(InteractableType.CRATE, 1f, 3f, 2f, (float) Math.PI), placement);
  }
}
