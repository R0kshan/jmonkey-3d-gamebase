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
import java.util.Optional;
import org.project.r0kshan.character.CharacterAnimationControl;
import org.project.r0kshan.character.CharacterModel;
import org.project.r0kshan.character.Motion;
import org.project.r0kshan.climb.ClimbControl;
import org.project.r0kshan.input.Subscription;

/**
 * The player's character: runs relative to the camera, jumps, pushes, climbs and animates.
 * Needs a {@link BulletAppState} attached before it. While disabled the character stays in the
 * world but ignores the keys and the mouse.
 */
public class PlayerState extends BaseAppState {
  private static final float PUSH_REACH = 0.35f;
  private static final float PUSH_HEIGHT = 0.9f;

  private final PlayerInput<?> input;
  private final CharacterModel model;
  private final CharacterBody size;
  private final Vector3f startFeet;
  private final Vector3f startFacing;
  private Subscription jumping;
  private Spatial character;
  private BetterCharacterControl body;
  private CharacterAnimationControl animation;
  private ClimbControl climb;
  private ThirdPersonCamera camera;
  private float groundFriction;
  private float secondsInAir;
  private Runnable jumped = () -> {};

  /**
   * Creates a character of this model and body, moved by this input, standing here and facing that
   * way.
   */
  public PlayerState(final PlayerInput<?> input, final CharacterModel model,
      final CharacterBody size, final Vector3f feet, final Vector3f facing) {
    super();
    this.input = input;
    this.model = model;
    this.size = size;
    this.startFeet = feet.clone();
    this.startFacing = facing.clone();
  }

  @Override
  protected void initialize(final Application app) {
    jumping = input.onJump(this::jump);
    character = app.getAssetManager().loadModel(model.assetPath());
    animation = new CharacterAnimationControl(() -> new Motion(climb.getPhase(),
        input.isMoving(), input.isSprinting(), isPushing(), secondsInAir), model);
    body = new BetterCharacterControl(size.capsuleRadius(), size.capsuleHeight(), size.mass());
    groundFriction = body.getRigidBody().getFriction();
    climb = new ClimbControl(input::climbInput, size.climbing());
    character.addControl(animation);
    character.addControl(body);
    character.addControl(climb);
    camera = ThirdPersonCamera.follow(app.getCamera(), character, app.getInputManager(), input);
    ((SimpleApplication) app).getRootNode().attachChild(character);
    physicsSpace().orElseThrow().add(body);
    body.warp(startFeet);
    body.setViewDirection(startFacing);
  }

  @Override
  protected void cleanup(final Application app) {
    physicsSpace().ifPresent(space -> space.remove(body));
    character.removeFromParent();
    jumping.cancel();
    camera.cleanupWithInput(app.getInputManager());
    character.removeControl(camera);
  }

  @Override
  protected void onEnable() {
    input.setActive(true);
    camera.setEnabled(true);
    getApplication().getInputManager().setCursorVisible(false);
  }

  @Override
  protected void onDisable() {
    input.setActive(false);
    camera.setEnabled(false);
  }

  /** The character's feet in the world; the origin before the character exists. */
  public Vector3f getFeet() {
    return character == null ? new Vector3f() : character.getWorldTranslation();
  }

  /** The direction the character faces. */
  public Vector3f getFacing() {
    return body == null ? startFacing.clone() : body.getViewDirection();
  }

  /** Runs this each time the character jumps off the ground, to play a sound for instance. */
  public void setOnJump(final Runnable listener) {
    this.jumped = listener;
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
      final float sprint = input.isSprinting() ? size.sprintFactor() : 1f;
      final float speed = size.runSpeed() * sprint;
      Steering.run(body, getApplication().getCamera(), input.movement(), speed, tpf);
    }
  }

  private void jump() {
    if (input.isActive() && climb.isClimbing()) {
      climb.jump();
    } else if (input.isActive() && body.isOnGround()) {
      body.jump();
      animation.playJump();
      jumped.run();
    }
  }

  private boolean isPushing() {
    boolean pushing = false;
    if (input.isMoving()) {
      final Vector3f rayStart = getFeet().add(0, PUSH_HEIGHT, 0);
      final Vector3f rayEnd = rayStart.add(
          body.getViewDirection().mult(size.capsuleRadius() + PUSH_REACH));
      final PhysicsRigidBody self = body.getRigidBody();
      pushing = physicsSpace().orElseThrow().rayTest(rayStart, rayEnd).stream()
          .map(PhysicsRayTestResult::getCollisionObject)
          .anyMatch(hit -> hit instanceof PhysicsRigidBody other && other.isDynamic()
              && !self.equals(other));
    }
    return pushing;
  }

  /** The physics space, gone once the physics state has been detached. */
  private Optional<PhysicsSpace> physicsSpace() {
    return Optional.ofNullable(getState(BulletAppState.class))
        .map(BulletAppState::getPhysicsSpace);
  }
}
