package org.project.r0kshan.interactables;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * Checks the test course: it uses every interactable, stays on the ground and leaves the spawn
 * clear.
 */
public class InteractableLayoutTest {
  private static final float GROUND_LIMIT = 45f;
  private static final float SPAWN_CLEARANCE = 2f;

  private final List<Placement> layout = InteractableLayout.testArea();

  @Test
  public void testEveryInteractableTypeIsPlacedAtLeastOnce() {
    final Set<InteractableType> missing = EnumSet.allOf(InteractableType.class);
    layout.forEach(placement -> missing.remove(placement.type()));
    assertTrue(missing.isEmpty(), "Never placed: " + missing);
  }

  @Test
  public void testPropsStayOnTheGround() {
    for (final Placement placement : layout) {
      assertTrue(Math.abs(placement.positionX()) < GROUND_LIMIT, placement + " x");
      assertTrue(Math.abs(placement.positionZ()) < GROUND_LIMIT, placement + " z");
      assertTrue(placement.baseHeight() >= 0, placement + " height");
    }
  }

  @Test
  public void testSpawnPointIsClear() {
    for (final Placement placement : layout) {
      final double distance = Math.hypot(placement.positionX(), placement.positionZ());
      assertTrue(distance > SPAWN_CLEARANCE, placement + " is " + distance + " m from the spawn");
    }
  }

  @Test
  public void testPlacementHelpersKeepTheOtherValues() {
    final Placement placement = Placement.place(InteractableType.CRATE, 1f, 2f)
        .raisedTo(3f)
        .turnedTo(180f);
    assertEquals(new Placement(InteractableType.CRATE, 1f, 3f, 2f, (float) Math.PI), placement);
  }
}
