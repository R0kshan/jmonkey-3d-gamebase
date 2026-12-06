package org.project.r0kshan;

import com.jme3.asset.AssetManager;
import com.jme3.bounding.BoundingBox;
import com.jme3.math.Vector3f;
import com.jme3.scene.Spatial;
import junit.framework.TestCase;
import org.project.r0kshan.interactables.InteractableType;

/**
 * Loads every physics test interactable the way the game does and checks its size and origin.
 *
 * <p>Interactables that move (dynamic rigid bodies) must be centred on their origin, because Bullet
 * uses the origin as the centre of mass. Static interactables must have their origin at the centre
 * of their base, so placing them at y = 0 sits them on the ground. See docs/INTERACTABLES.md.
 */
public class InteractableAssetsTest extends TestCase {

  private static final String MODELS_PATH = "Models/Interactables/";
  // Exported meshes are rounded to float precision; a millimetre is plenty
  private static final float TOLERANCE = 1e-3f;

  private AssetManager assetManager;

  @Override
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
    assertTrue(message + ": expected " + expected + " but was " + actual,
        expected.distance(actual) < TOLERANCE);
  }

  public void testOriginsFollowTheirKindsRule() {
    for (final InteractableType type : InteractableType.values()) {
      final BoundingBox bounds = boundsOf(type.getModelName());
      final Vector3f centre = bounds.getCenter();
      // With the origin at 0, the bottom must sit where the kind puts it: -half height for
      // centred kinds, 0 for kinds whose origin is at the base
      final float origin = type.getKind().originHeight(0f, bounds.getYExtent());
      assertEquals(type + " bottom", -origin, bounds.getMin(null).y, TOLERANCE);
      assertEquals(type + " centre x", 0f, centre.x, TOLERANCE);
      assertEquals(type + " centre z", 0f, centre.z, TOLERANCE);
    }
  }

  /** Sizes are in metres, in jME axes: x, y = up, z. Catches wrong scale or a lost Y-up. */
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

  public void testUprightPropsStandAlongTheUpAxis() {
    assertEquals("Pillar height", 3f, sizeOf(boundsOf("Pillar")).y, TOLERANCE);
    assertEquals("Barrel height", 0.9f, sizeOf(boundsOf("Barrel")).y, TOLERANCE);
    // The coin stands on its edge: thin along z, full diameter upright
    final Vector3f coin = sizeOf(boundsOf("Coin"));
    assertEquals("Coin height", 0.4f, coin.y, TOLERANCE);
    assertEquals("Coin thickness", 0.04f, coin.z, TOLERANCE);
  }
}
