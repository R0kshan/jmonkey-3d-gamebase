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

/** Climbs the real climbing interactables in a physics space, frame by frame as the game does. */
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
  private ClimbSettings settings = ClimbSettings.DEFAULT;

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

  private void standBefore(final ClimbTestModel interactable, final float distance) {
    world.attachChild(InteractableFactory.create(assets, Placement.place(interactable, 0f, 0f)));
    world.attachChild(character);
    character.setLocalTranslation(0f, 0f, distance);
    body = new BetterCharacterControl(0.4f, 1.7f, 80f);
    body.getRigidBody().setFriction(0f);
    character.addControl(body);
    body.setViewDirection(new Vector3f(0f, 0f, -1f));
    climb = new ClimbControl(input::get, settings);
    character.addControl(climb);
    space.addAll(world);
  }

  private void run(final float seconds) {
    for (float time = 0; time < seconds; time += FRAME) {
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
    standBefore(ClimbTestModel.CLIMB_BLOCK, 3f);
    input.set(FORWARD);
    run(1.5f);
    assertEquals(ClimbPhase.HANGING, climb.getPhase());
    assertEquals(1.3f, feet().z, TOLERANCE);
  }

  public void testAShorterReachCannotGrabAHeadHighLedge() {
    settings = new ClimbSettings(1.2f, 0.8f, 1f, 0.6f, 0.5f, 1.3f, 1.8f);
    standBefore(ClimbTestModel.CLIMB_BLOCK, 3f);
    input.set(FORWARD);
    run(1.5f);
    assertEquals(ClimbPhase.NONE, climb.getPhase());
  }

  public void testASlowerClimbUpTakesLonger() {
    settings = new ClimbSettings(1.2f, 0.8f, 3f, 0.6f, 0.5f, 1.3f, 2.3f);
    standBefore(ClimbTestModel.CLIMB_BLOCK, 3f);
    input.set(FORWARD);
    run(1.5f);
    input.set(IDLE);
    climb.jump();
    run(2f);
    assertEquals(ClimbPhase.CLIMBING_UP, climb.getPhase());
  }

  public void testClimbUpEndsStandingOnTop() {
    standBefore(ClimbTestModel.CLIMB_BLOCK, 3f);
    input.set(FORWARD);
    run(1.5f);
    input.set(IDLE);
    climb.jump();
    assertEquals(ClimbPhase.CLIMBING_UP, climb.getPhase());
    run(1.2f);
    assertEquals(ClimbPhase.NONE, climb.getPhase());
    run(1f);
    assertEquals(2f, feet().y, TOLERANCE);
    assertEquals(0.5f, feet().z, TOLERANCE);
  }

  public void testWaistHighLedgeIsClimbedStraightOnto() {
    standBefore(ClimbTestModel.CLIMB_BLOCK_LOW, 2.5f);
    input.set(FORWARD);
    run(1f);
    assertEquals(ClimbPhase.CLIMBING_UP, climb.getPhase());
    input.set(IDLE);
    run(2f);
    assertEquals(1.2f, feet().y, TOLERANCE);
  }

  public void testJumpGrabShimmyAndDrop() {
    standBefore(ClimbTestModel.LEDGE_WALL, 1f);
    input.set(FORWARD);
    run(0.3f);
    body.jump();
    run(1f);
    assertEquals("grabbed the 3.2 m ledge in the air", ClimbPhase.HANGING, climb.getPhase());
    assertEquals(1.2f, feet().y, TOLERANCE);

    input.set(new ClimbInput(false, 0f, 1f, false));
    run(1f);
    assertEquals(ClimbPhase.SHIMMYING, climb.getPhase());
    assertEquals(-1.2f, feet().x, 0.1f);
    run(5f);
    assertEquals(ClimbPhase.HANGING, climb.getPhase());
    assertTrue("stopped at the end: " + feet(), feet().x > -4.1f && feet().x < -3.3f);

    input.set(new ClimbInput(false, 0f, 0f, true));
    run(1.5f);
    assertEquals(ClimbPhase.NONE, climb.getPhase());
    assertEquals("fell back to the ground", 0f, feet().y, TOLERANCE);
  }

  private void holdOnToRockWall() {
    standBefore(ClimbTestModel.ROCK_WALL, 2f);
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
    run(6.5f);
    assertEquals(ClimbPhase.CLIMBING_UP, climb.getPhase());
    input.set(IDLE);
    run(1.5f);
    assertEquals(ClimbPhase.NONE, climb.getPhase());
    assertEquals("standing on the 6 m top", 6f, feet().y, TOLERANCE);
  }

  public void testClimbingSidewaysStopsAtTheEdge() {
    holdOnToRockWall();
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
    standBefore(ClimbTestModel.WALL, 2f);
    input.set(FORWARD);
    run(1.5f);
    assertEquals(ClimbPhase.NONE, climb.getPhase());
    assertEquals(0f, feet().y, TOLERANCE);
  }
}
