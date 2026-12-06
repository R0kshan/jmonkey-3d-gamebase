package org.project.r0kshan.player;

import com.jme3.app.Application;
import com.jme3.app.SimpleApplication;
import com.jme3.app.state.BaseAppState;
import com.jme3.bullet.BulletAppState;
import com.jme3.bullet.PhysicsSpace;
import com.jme3.bullet.collision.PhysicsRayTestResult;
import com.jme3.bullet.control.BetterCharacterControl;
import com.jme3.bullet.objects.PhysicsRigidBody;
import com.jme3.math.Vector3f;
import com.jme3.scene.Spatial;
import org.project.r0kshan.character.CharacterAnimationControl;
import org.project.r0kshan.character.Motion;
import org.project.r0kshan.climb.ClimbControl;

/**
 * The player's character: runs relative to the camera, jumps, pushes, climbs and animates.
 * Needs a {@link BulletAppState} attached before it.
 */
public class PlayerState extends BaseAppState {
  private static final String MODEL = "Models/Mannequin/Mannequin.glb";
  private static final float RUN_SPEED = 6f;
  private static final float SPRINT_FACTOR = 1.6f;
  private static final float CAPSULE_RADIUS = 0.4f;
  private static final float CAPSULE_HEIGHT = 1.7f;
  private static final float MASS = 80f;
  private static final float PUSH_REACH = 0.35f;
  private static final float PUSH_HEIGHT = 0.9f;

  private final PlayerInput input = new PlayerInput(this::jump);
  private Spatial character;
  private BetterCharacterControl body;
  private CharacterAnimationControl animation;
  private ClimbControl climb;
  private ThirdPersonCamera camera;
  private float groundFriction;
  private float secondsInAir;

  /** Creates the state. */
  public PlayerState() {
    super();
    // Everything is built in initialize, once physics and assets are ready
  }

  @Override
  protected void initialize(final Application app) {
    character = app.getAssetManager().loadModel(MODEL);
    animation = new CharacterAnimationControl(() -> new Motion(climb.getPhase(),
        input.isMoving(), input.isSprinting(), isPushing(), secondsInAir));
    body = new BetterCharacterControl(CAPSULE_RADIUS, CAPSULE_HEIGHT, MASS);
    groundFriction = body.getRigidBody().getFriction();
    climb = new ClimbControl(input::climbInput);
    character.addControl(animation);
    character.addControl(body);
    character.addControl(climb);
    camera = ThirdPersonCamera.follow(app.getCamera(), character, app.getInputManager(),
        input::isAdjustingTilt);
  }

  @Override
  protected void cleanup(final Application app) {
    character.removeControl(camera);
  }

  @Override
  protected void onEnable() {
    ((SimpleApplication) getApplication()).getRootNode().attachChild(character);
    physicsSpace().add(body);
    input.register(getApplication().getInputManager());
  }

  @Override
  protected void onDisable() {
    input.unregister(getApplication().getInputManager());
    final PhysicsSpace space = physicsSpace();
    if (space != null) {
      space.remove(body);
    }
    character.removeFromParent();
  }

  /** The character's feet in the world; the origin before the character exists. */
  public Vector3f getFeet() {
    return character == null ? new Vector3f() : character.getWorldTranslation();
  }

  /** Plays the pick-up animation, for when the character collects something. */
  public void playPickUp() {
    if (animation != null) {
      animation.playPickUp();
    }
  }

  @Override
  public void update(final float tpf) {
    if (climb.isClimbing()) {
      secondsInAir = 0f;
    } else {
      secondsInAir = body.isOnGround() ? 0f : secondsInAir + tpf;
      final boolean standingStill = body.isOnGround() && !input.isMoving();
      body.getRigidBody().setFriction(standingStill ? groundFriction : 0f);
      final float speed = input.isSprinting() ? RUN_SPEED * SPRINT_FACTOR : RUN_SPEED;
      Steering.run(body, getApplication().getCamera(), input.movement(), speed, tpf);
    }
  }

  private void jump() {
    if (climb.isClimbing()) {
      climb.jump();
    } else if (body.isOnGround()) {
      body.jump();
      animation.playJump();
    }
  }

  private boolean isPushing() {
    boolean pushing = false;
    if (input.isMoving()) {
      final Vector3f rayStart = getFeet().add(0, PUSH_HEIGHT, 0);
      final Vector3f rayEnd = rayStart.add(
          body.getViewDirection().mult(CAPSULE_RADIUS + PUSH_REACH));
      final PhysicsRigidBody self = body.getRigidBody();
      pushing = physicsSpace().rayTest(rayStart, rayEnd).stream()
          .map(PhysicsRayTestResult::getCollisionObject)
          .anyMatch(hit -> hit instanceof PhysicsRigidBody other && other.isDynamic()
              && !self.equals(other));
    }
    return pushing;
  }

  private PhysicsSpace physicsSpace() {
    return getState(BulletAppState.class, true).getPhysicsSpace();
  }
}
