package org.project.r0kshan.climb;

import com.jme3.asset.AssetManager;
import com.jme3.bullet.PhysicsSpace;
import com.jme3.bullet.collision.shapes.PlaneCollisionShape;
import com.jme3.bullet.control.BetterCharacterControl;
import com.jme3.bullet.objects.PhysicsBody;
import com.jme3.bullet.objects.PhysicsRigidBody;
import com.jme3.math.Plane;
import com.jme3.math.Vector3f;
import com.jme3.scene.Node;
import com.jme3.system.NativeLibraryLoader;
import java.util.concurrent.atomic.AtomicReference;
import junit.framework.TestCase;
import org.project.r0kshan.TestAssets;
import org.project.r0kshan.interactables.InteractableFactory;
import org.project.r0kshan.interactables.Placement;
import org.project.r0kshan.interactables.InteractableType;

/**
 * Climbs the real climbing interactables in a physics space, frame by frame as the game does.
 *
 * <p>Each interactable is placed at the origin, so its front wall faces +Z; the character starts in
 * front of it facing -Z, and the test holds the controls the player would.
 */
public class ClimbControlTest extends TestCase {

  private static final float FRAME = 1f / 60f;
  private static final float RUN_SPEED = 3f;
  private static final ClimbInput IDLE = new ClimbInput(false, 0f, 0f, false);
  private static final ClimbInput FORWARD = new ClimbInput(true, 0f, 0f, false);
  private static final float TOLERANCE = 0.05f;

  private final Node world = new Node("World");
  private final Node character = new Node("Character");
  private final AtomicReference<ClimbInput> input = new AtomicReference<>(IDLE);
  private PhysicsSpace space;
  private AssetManager assets;
  private BetterCharacterControl body;
  private ClimbControl climb;

  @Override
  protected void setUp() {
    NativeLibraryLoader.loadNativeLibrary("bulletjme", true);
    space = new PhysicsSpace(PhysicsSpace.BroadphaseType.DBVT);
    space.addCollisionObject(new PhysicsRigidBody(
        new PlaneCollisionShape(new Plane(Vector3f.UNIT_Y, 0f)), PhysicsBody.massForStatic));
    assets = TestAssets.create();
  }

  @Override
  protected void tearDown() {
    space.destroy();
  }

  /** Puts one interactable at the origin and the character facing it, a few metres in front. */
  private void standBefore(final InteractableType interactable, final float distance) {
    world.attachChild(InteractableFactory.create(assets, Placement.place(interactable, 0f, 0f)));
    world.attachChild(character);
    character.setLocalTranslation(0f, 0f, distance);
    body = new BetterCharacterControl(0.4f, 1.7f, 80f);
    character.addControl(body);
    body.setViewDirection(new Vector3f(0f, 0f, -1f));
    climb = new ClimbControl(input::get);
    character.addControl(climb);
    space.addAll(world);
  }

  private void run(final float seconds) {
    for (float time = 0; time < seconds; time += FRAME) {
      // The game walks the character while a movement key is held and it is not climbing
      final boolean walking = input.get().moving() && !climb.isClimbing();
      body.setWalkDirection(walking ? new Vector3f(0f, 0f, -RUN_SPEED) : Vector3f.ZERO);
      space.update(FRAME, 1);
      world.updateLogicalState(FRAME);
      world.updateGeometricState();
    }
  }

  private Vector3f feet() {
    return character.getWorldTranslation();
  }

  public void testRunningIntoAHeadHighLedgeGrabsIt() {
    standBefore(InteractableType.CLIMB_BLOCK, 3f);
    input.set(FORWARD);
    run(1.5f);
    assertEquals(ClimbPhase.HANGING, climb.getPhase());
    // The block's front face is at z = 1; hanging puts the body just out from it
    assertEquals(1.3f, feet().z, TOLERANCE);
  }

  public void testClimbUpEndsStandingOnTop() {
    standBefore(InteractableType.CLIMB_BLOCK, 3f);
    input.set(FORWARD);
    run(1.5f);
    input.set(IDLE);
    climb.jump();
    assertEquals(ClimbPhase.CLIMBING_UP, climb.getPhase());
    run(1.2f);
    assertEquals(ClimbPhase.NONE, climb.getPhase());
    // Back under physics, the character must stay on top rather than fall through
    run(1f);
    assertEquals(2f, feet().y, TOLERANCE);
    assertEquals(0.5f, feet().z, TOLERANCE);
  }

  public void testWaistHighLedgeIsClimbedStraightOnto() {
    standBefore(InteractableType.CLIMB_BLOCK_LOW, 2.5f);
    input.set(FORWARD);
    run(1f);
    assertEquals(ClimbPhase.CLIMBING_UP, climb.getPhase());
    input.set(IDLE);
    run(2f);
    assertEquals(1.2f, feet().y, TOLERANCE);
  }

  public void testJumpGrabShimmyAndDrop() {
    standBefore(InteractableType.LEDGE_WALL, 1f);
    input.set(FORWARD);
    run(0.3f);
    body.jump();
    run(1f);
    assertEquals("grabbed the 3.2 m ledge in the air", ClimbPhase.HANGING, climb.getPhase());
    assertEquals(1.2f, feet().y, TOLERANCE);

    // Facing -Z, the character's left is -X
    input.set(new ClimbInput(false, 0f, 1f, false));
    run(1f);
    assertEquals(ClimbPhase.SHIMMYING, climb.getPhase());
    assertEquals(-1.2f, feet().x, 0.1f);
    // The wall is 8 m wide: the character stops near its end instead of letting go
    run(5f);
    assertEquals(ClimbPhase.HANGING, climb.getPhase());
    assertTrue("stopped at the end: " + feet(), feet().x > -4.1f && feet().x < -3.3f);

    input.set(new ClimbInput(false, 0f, 0f, true));
    run(1.5f);
    assertEquals(ClimbPhase.NONE, climb.getPhase());
    assertEquals("fell back to the ground", 0f, feet().y, TOLERANCE);
  }

  /** Runs into the rock wall and holds on to it. */
  private void holdOnToRockWall() {
    standBefore(InteractableType.ROCK_WALL, 2f);
    input.set(FORWARD);
    run(1f);
    assertEquals(ClimbPhase.WALL_HOLDING, climb.getPhase());
  }

  public void testRockWallIsClimbedUpAndDown() {
    holdOnToRockWall();
    input.set(new ClimbInput(true, 1f, 0f, false));
    run(2f);
    assertEquals(ClimbPhase.WALL_CLIMBING, climb.getPhase());
    assertEquals("0.8 m/s up the face", 1.6f, feet().y, 0.1f);
    assertTrue("stays close to the face: " + feet(), feet().z > 0.7f && feet().z < 1.4f);

    input.set(new ClimbInput(true, -1f, 0f, false));
    run(1f);
    assertEquals(ClimbPhase.WALL_DESCENDING, climb.getPhase());
    run(2f);
    assertEquals("stepped off at the bottom", ClimbPhase.NONE, climb.getPhase());
    assertEquals(0f, feet().y, TOLERANCE);
  }

  public void testClimbingPastTheTopPullsUpOntoIt() {
    holdOnToRockWall();
    input.set(new ClimbInput(true, 1f, 0f, false));
    // About 6 s to the top at 0.8 m/s; the pull-up then plays on its own. Let go of the key
    // before it ends, or the character walks on and off the 1.2 m deep top.
    run(6.5f);
    assertEquals(ClimbPhase.CLIMBING_UP, climb.getPhase());
    input.set(IDLE);
    run(1.5f);
    assertEquals(ClimbPhase.NONE, climb.getPhase());
    assertEquals("standing on the 6 m top", 6f, feet().y, TOLERANCE);
  }

  public void testClimbingSidewaysStopsAtTheEdge() {
    holdOnToRockWall();
    // Facing -Z, the character's left is -X; the wall is 6 m wide
    input.set(new ClimbInput(true, 0f, 1f, false));
    run(6f);
    assertEquals(ClimbPhase.WALL_HOLDING, climb.getPhase());
    assertTrue("stopped at the edge: " + feet(), feet().x < -2.4f && feet().x > -3.1f);
  }

  public void testJumpKeyLetsGoOfTheWall() {
    holdOnToRockWall();
    input.set(new ClimbInput(true, 1f, 0f, false));
    run(1.5f);
    input.set(IDLE);
    climb.jump();
    run(1.5f);
    assertEquals(ClimbPhase.NONE, climb.getPhase());
    assertEquals("fell back down", 0f, feet().y, TOLERANCE);
  }

  public void testOrdinaryWallsAreNotClimbable() {
    standBefore(InteractableType.WALL, 2f);
    input.set(FORWARD);
    run(1.5f);
    assertEquals(ClimbPhase.NONE, climb.getPhase());
    assertEquals(0f, feet().y, TOLERANCE);
  }
}
