package org.project.r0kshan.interactables;

import com.jme3.asset.AssetManager;
import com.jme3.bullet.PhysicsSpace;
import com.jme3.bullet.collision.shapes.PlaneCollisionShape;
import com.jme3.bullet.control.RigidBodyControl;
import com.jme3.bullet.objects.PhysicsBody;
import com.jme3.bullet.objects.PhysicsRigidBody;
import com.jme3.math.Plane;
import com.jme3.math.Vector3f;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.system.NativeLibraryLoader;
import java.util.Comparator;
import java.util.List;
import junit.framework.TestCase;
import org.project.r0kshan.TestAssets;

/**
 * Drops the whole test course into a real physics space and lets it run, as the game does but
 * without a display: interactables must settle where they were placed instead of sinking through
 * the floor or exploding out of each other.
 */
public class InteractablePhysicsTest extends TestCase {

  private static final float STEP = 1f / 60f;
  private static final int SIMULATED_SECONDS = 4;
  private static final float TOLERANCE = 0.1f;

  private final Node course = new Node("Course");
  private PhysicsSpace space;

  @Override
  protected void setUp() {
    // The game's window does this on start; tests have no window
    NativeLibraryLoader.loadNativeLibrary("bulletjme", true);
    space = new PhysicsSpace(PhysicsSpace.BroadphaseType.DBVT);
    space.addCollisionObject(new PhysicsRigidBody(
        new PlaneCollisionShape(new Plane(Vector3f.UNIT_Y, 0f)), PhysicsBody.massForStatic));

    final AssetManager assets = TestAssets.create();
    for (final Placement placement : InteractableLayout.testArea()) {
      course.attachChild(InteractableFactory.create(assets, placement));
    }
    space.addAll(course);
    for (int step = 0; step < SIMULATED_SECONDS / STEP; step++) {
      space.update(STEP, 1);
    }
  }

  @Override
  protected void tearDown() {
    space.destroy();
  }

  private List<Vector3f> locationsOf(final InteractableType type) {
    return course.getChildren().stream()
        .filter(interactable -> type.getModelName().equals(interactable.getName()))
        .map(interactable -> interactable.getControl(RigidBodyControl.class).getPhysicsLocation())
        .toList();
  }

  public void testNothingFallsThroughTheFloor() {
    for (final Spatial interactable : course.getChildren()) {
      final RigidBodyControl body = interactable.getControl(RigidBodyControl.class);
      // Static interactables have their origin on the floor and never move; check the moving ones
      if (body != null && body.isDynamic()) {
        assertTrue(interactable.getName() + " sank to " + body.getPhysicsLocation(),
            body.getPhysicsLocation().y > 0);
      }
    }
  }

  /** Checks a stack at (x, z) in the layout still has one interactable on top of another. */
  private void assertStackStands(final InteractableType type, final float height, final float x,
      final float z) {
    final List<Vector3f> stack = locationsOf(type).stream()
        .filter(interactable -> interactable.distance(new Vector3f(x, interactable.y, z)) < 1f)
        .sorted(Comparator.comparingDouble(interactable -> interactable.y))
        .toList();
    for (int level = 0; level < stack.size(); level++) {
      final Vector3f interactable = stack.get(level);
      final String name = type.getModelName() + " " + level;
      assertEquals(name + " height", (level + 0.5f) * height, interactable.y, TOLERANCE);
      assertEquals(name + " x", x, interactable.x, TOLERANCE);
      assertEquals(name + " z", z, interactable.z, TOLERANCE);
    }
  }

  public void testCrateStackStillStands() {
    assertStackStands(InteractableType.CRATE, 1f, 5f, 8f);
  }

  public void testBrickTowerStillStands() {
    assertStackStands(InteractableType.BRICK, 0.2f, -5f, 8f);
  }

  public void testBoulderRollsDownTheRamp() {
    final Vector3f boulder = locationsOf(InteractableType.BOULDER).get(0);
    // It started at the top (z = -1, about 1.7 m up) and the ramp descends towards +Z
    assertTrue("rolled downhill to " + boulder, boulder.z > 1f);
    assertTrue("ended lower: " + boulder, boulder.y < 1f);
  }
}
