package org.project.r0kshan.interactables;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.jme3.math.Vector3f;
import com.jme3.scene.Node;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Checks when a collectible is picked up and what happens then. */
public class CollectibleControlTest {
  private static final float FRAME = 1f / 60f;

  private final Node world = new Node("World");
  private final Node item = new Node("Coin");
  private final AtomicInteger pickups = new AtomicInteger();

  @BeforeEach
  protected void setUp() {
    item.setLocalTranslation(0f, 0.7f, 0f);
    world.attachChild(item);
  }

  private void collectFrom(final Vector3f collectorFeet) {
    item.addControl(new CollectibleControl(() -> collectorFeet, pickups::incrementAndGet));
    world.updateLogicalState(FRAME);
  }

  @Test
  public void testReachIsMeasuredFromTheCollectorsWaist() {
    assertTrue(CollectibleControl.isWithinReach(new Vector3f(0, 1, 0), Vector3f.ZERO));
    assertFalse(CollectibleControl.isWithinReach(new Vector3f(0.9f, 0, 0), Vector3f.ZERO));
    assertFalse(CollectibleControl.isWithinReach(new Vector3f(2, 1, 0), Vector3f.ZERO));
  }

  @Test
  public void testBobbingStaysSmall() {
    for (float seconds = 0; seconds < 10; seconds += FRAME) {
      assertTrue(Math.abs(CollectibleControl.bobOffset(seconds)) <= 0.1f);
    }
  }

  @Test
  public void testItemInReachIsRemovedAndCountedOnce() {
    collectFrom(new Vector3f(0.3f, 0f, 0f));
    assertNull(item.getParent(), "removed from the scene");
    assertEquals(1, pickups.get());

    world.updateLogicalState(FRAME);
    assertEquals(1, pickups.get(), "counted once");
  }

  @Test
  public void testItemOutOfReachStaysAndSpins() {
    collectFrom(new Vector3f(5f, 0f, 0f));
    assertSame(world, item.getParent());
    assertEquals(0, pickups.get());
    assertTrue(Math.abs(item.getLocalRotation().getY()) > 0f, "spins");
  }

  @Test
  public void testHudShowsProgress() {
    assertEquals("Collected: 2 / 8", InteractablesState.hudText(2, 8));
  }
}
