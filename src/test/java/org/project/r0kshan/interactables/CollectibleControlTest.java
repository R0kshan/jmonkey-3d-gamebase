package org.project.r0kshan.interactables;

import com.jme3.math.Vector3f;
import com.jme3.scene.Node;
import java.util.concurrent.atomic.AtomicInteger;
import junit.framework.TestCase;

/**
 * Checks when a collectible is picked up and what happens then.
 */
public class CollectibleControlTest extends TestCase {

  private static final float FRAME = 1f / 60f;

  private final Node world = new Node("World");
  private final Node item = new Node("Coin");
  private final AtomicInteger pickups = new AtomicInteger();

  @Override
  protected void setUp() {
    item.setLocalTranslation(0f, 0.7f, 0f);
    world.attachChild(item);
  }

  private void collectFrom(final Vector3f collectorFeet) {
    item.addControl(new CollectibleControl(() -> collectorFeet, pickups::incrementAndGet));
    world.updateLogicalState(FRAME);
  }

  public void testReachIsMeasuredFromTheCollectorsWaist() {
    // An item at waist height right above the feet is in reach
    assertTrue(CollectibleControl.isWithinReach(new Vector3f(0, 1, 0), Vector3f.ZERO));
    // On the ground just under 1 m to the side: the waist is too far
    assertFalse(CollectibleControl.isWithinReach(new Vector3f(0.9f, 0, 0), Vector3f.ZERO));
    assertFalse(CollectibleControl.isWithinReach(new Vector3f(2, 1, 0), Vector3f.ZERO));
  }

  public void testBobbingStaysSmall() {
    for (float seconds = 0; seconds < 10; seconds += FRAME) {
      assertTrue(Math.abs(CollectibleControl.bobOffset(seconds)) <= 0.1f);
    }
  }

  public void testItemInReachIsRemovedAndCountedOnce() {
    collectFrom(new Vector3f(0.3f, 0f, 0f));
    assertNull("removed from the scene", item.getParent());
    assertEquals(1, pickups.get());

    world.updateLogicalState(FRAME);
    assertEquals("counted once", 1, pickups.get());
  }

  public void testItemOutOfReachStaysAndSpins() {
    collectFrom(new Vector3f(5f, 0f, 0f));
    assertSame(world, item.getParent());
    assertEquals(0, pickups.get());
    assertFalse("spins", item.getLocalRotation().getY() == 0f);
  }

  public void testHudShowsProgress() {
    assertEquals("Collected: 2 / 8", InteractablesState.hudText(2, 8));
  }
}
