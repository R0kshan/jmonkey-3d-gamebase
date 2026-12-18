package org.project.r0kshan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.jme3.asset.AssetManager;
import com.jme3.bounding.BoundingBox;
import com.jme3.math.Vector3f;
import com.jme3.scene.Spatial;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.project.r0kshan.interactables.InteractableType;

/** Loads every physics test interactable the way the game does and checks its size and origin. */
public class InteractableAssetsTest {
  private static final String MODELS_PATH = "Models/Interactables/";
  private static final float TOLERANCE = 1e-3f;

  private AssetManager assetManager;

  @BeforeEach
  protected void setUp() {
    assetManager = TestAssets.create();
  }

  private BoundingBox boundsOf(final String interactable) {
    final Spatial model = assetManager.loadModel(MODELS_PATH + interactable + ".glb");
    model.updateGeometricState();
    return (BoundingBox) model.getWorldBound();
  }

  private static Vector3f sizeOf(final BoundingBox bounds) {
    return bounds.getExtent(null).multLocal(2);
  }

  private static void assertVector(final String message, final Vector3f expected,
      final Vector3f actual) {
    assertTrue(expected.distance(actual) < TOLERANCE,
        message + ": expected " + expected + " but was " + actual);
  }

  @Test
  public void testOriginsFollowTheirKindsRule() {
    for (final InteractableType type : InteractableType.values()) {
      final BoundingBox bounds = boundsOf(type.getModelName());
      final Vector3f centre = bounds.getCenter();
      final float origin = type.getKind().originHeight(0f, bounds.getYExtent());
      assertEquals(-origin, bounds.getMin(null).y, TOLERANCE, type + " bottom");
      assertEquals(0f, centre.x, TOLERANCE, type + " centre x");
      assertEquals(0f, centre.z, TOLERANCE, type + " centre z");
    }
  }

  /** Sizes are in metres, in jME axes: x, y = up, z. */
  @Test
  public void testRegularPropsHaveTheirDocumentedSize() {
    assertVector("Crate", new Vector3f(1f, 1f, 1f), sizeOf(boundsOf("Crate")));
    assertVector("Brick", new Vector3f(0.4f, 0.2f, 0.2f), sizeOf(boundsOf("Brick")));
    assertVector("Plank", new Vector3f(2f, 0.08f, 0.3f), sizeOf(boundsOf("Plank")));
    assertVector("Ball", new Vector3f(0.5f, 0.5f, 0.5f), sizeOf(boundsOf("Ball")));
    assertVector("Wall", new Vector3f(4f, 2f, 0.3f), sizeOf(boundsOf("Wall")));
    assertVector("Ramp", new Vector3f(2f, 1f, 3f), sizeOf(boundsOf("Ramp")));
    assertVector("RampSteep", new Vector3f(2f, 1.5f, 1.5f), sizeOf(boundsOf("RampSteep")));
    assertVector("Stairs", new Vector3f(2f, 1f, 1.75f), sizeOf(boundsOf("Stairs")));
    assertVector("StairsTall", new Vector3f(2f, 2f, 2f), sizeOf(boundsOf("StairsTall")));
    assertVector("ClimbBlockLow", new Vector3f(2f, 1.2f, 1.5f),
        sizeOf(boundsOf("ClimbBlockLow")));
    assertVector("ClimbBlock", new Vector3f(2f, 2f, 2f), sizeOf(boundsOf("ClimbBlock")));
    assertVector("LedgeWall", new Vector3f(8f, 3.2f, 1f), sizeOf(boundsOf("LedgeWall")));
    assertVector("ClimbTower", new Vector3f(4f, 6f, 4f), sizeOf(boundsOf("ClimbTower")));
  }

  @Test
  public void testUprightPropsStandAlongTheUpAxis() {
    assertEquals(3f, sizeOf(boundsOf("Pillar")).y, TOLERANCE, "Pillar height");
    assertEquals(0.9f, sizeOf(boundsOf("Barrel")).y, TOLERANCE, "Barrel height");
    final Vector3f coin = sizeOf(boundsOf("Coin"));
    assertEquals(0.4f, coin.y, TOLERANCE, "Coin height");
    assertEquals(0.04f, coin.z, TOLERANCE, "Coin thickness");
  }
}
