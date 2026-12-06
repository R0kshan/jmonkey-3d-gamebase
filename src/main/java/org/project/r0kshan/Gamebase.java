package org.project.r0kshan;

import com.jme3.app.DebugKeysAppState;
import com.jme3.app.DetailedProfilerState;
import com.jme3.app.FlyCamAppState;
import com.jme3.app.SimpleApplication;
import com.jme3.app.StatsAppState;
import com.jme3.asset.plugins.ClasspathLocator;
import com.jme3.audio.AudioListenerState;
import com.jme3.bullet.BulletAppState;
import com.jme3.bullet.collision.PhysicsRayTestResult;
import com.jme3.bullet.control.BetterCharacterControl;
import com.jme3.bullet.objects.PhysicsRigidBody;
import com.jme3.input.ChaseCamera;
import com.jme3.input.KeyInput;
import com.jme3.input.MouseInput;
import com.jme3.input.controls.ActionListener;
import com.jme3.input.controls.KeyTrigger;
import com.jme3.input.controls.MouseButtonTrigger;
import com.jme3.light.AmbientLight;
import com.jme3.light.DirectionalLight;
import com.jme3.material.Material;
import com.jme3.math.ColorRGBA;
import com.jme3.math.FastMath;
import com.jme3.math.Quaternion;
import com.jme3.math.Vector2f;
import com.jme3.math.Vector3f;
import com.jme3.scene.Geometry;
import com.jme3.scene.Spatial;
import com.jme3.scene.shape.Quad;
import com.jme3.system.AppSettings;
import com.jme3.texture.Texture;
import java.util.HashSet;
import java.util.Set;
import java.util.prefs.BackingStoreException;
import lombok.extern.log4j.Log4j2;
import org.lwjgl.system.Configuration;
import org.project.r0kshan.character.CharacterAnimationControl;
import org.project.r0kshan.character.Motion;
import org.project.r0kshan.climb.ClimbControl;
import org.project.r0kshan.climb.ClimbInput;
import org.project.r0kshan.climb.ClimbPhase;
import org.project.r0kshan.interactables.InteractableLayout;
import org.project.r0kshan.interactables.InteractablesState;

/**
 * Main class for JMonkey gamebase showcasing a minimal world with basic environnemental
 * interactions.
 */
@Log4j2
// Entry class wiring the whole scene and the controls; split into AppStates as it grows
@SuppressWarnings({"PMD.ExcessiveImports", "PMD.TooManyMethods"})
public class Gamebase extends SimpleApplication {
  private static final String TITLE = "Gamebase";
  private static final String ASSETS_ROOT = "assets";
  private static final String FORWARD = "Forward";
  private static final String BACKWARD = "Backward";
  private static final String LEFT = "Left";
  private static final String RIGHT = "Right";
  private static final String SPRINT = "Sprint";
  private static final String JUMP = "Jump";
  private static final String ADJUST_TILT = "AdjustTilt";

  private static final String MODEL = "Models/Mannequin/Mannequin.glb";

  private static final float RUN_SPEED = 6f;
  private static final float SPRINT_FACTOR = 1.6f;
  private static final float FACING_TURN_SPEED = 6 * FastMath.PI;
  private static final float CAM_TURN_FACTOR = 5f;
  private static final float CAM_TILT_FACTOR = 0.5f;
  private static final float CAMERA_MAX_TILT = 60f * FastMath.DEG_TO_RAD;
  private static final float CHARACTER_RADIUS = 0.4f;
  private static final float CHARACTER_HEIGHT = 1.7f;
  private static final float CHARACTER_MASS = 80f;
  private static final float FILL_LIGHT = 0.45f;
  private static final float PUSH_REACH = 0.35f;
  private static final float PUSH_HEIGHT = 0.9f;

  private Spatial player;
  private BetterCharacterControl playerControl;
  private CharacterAnimationControl animation;
  private ClimbControl climb;
  private float secondsInAir;

  private final Set<String> held = new HashSet<>();
  private final ActionListener actionListener = (name, isPressed, tpf) -> {
    if (isPressed) {
      held.add(name);
    } else {
      held.remove(name);
    }
    if (JUMP.equals(name) && isPressed) {
      startJump();
    }
  };

  /** Constructor for the main class. */
  public Gamebase() {
    super(new StatsAppState(), new FlyCamAppState(), new AudioListenerState(),
        new DebugKeysAppState());
  }

  /** Starts the game, with the settings the player last chose. */
  // AppSettings extends HashMap, but jME's API requires that exact type
  @SuppressWarnings("PMD.LooseCoupling")
  public static void main(String[] args) {
    final boolean macOs = System.getProperty("os.name").startsWith("Mac");
    final boolean onFirstThread = macOs && System.getenv(
        "JAVA_STARTED_ON_FIRST_THREAD_" + ProcessHandle.current().pid()) != null;
    if (macOs && !onFirstThread) {
      Configuration.GLFW_LIBRARY_NAME.set("glfw_async");
    }

    final AppSettings settings = new AppSettings(true);
    settings.setTitle(TITLE);
    try {
      settings.load(TITLE);
    } catch (BackingStoreException e) {
      log.warn("Could not load saved settings, using defaults: {}", e.getMessage());
    }

    final Gamebase app = new Gamebase();
    app.setSettings(settings);
    if (onFirstThread) {
      log.warn("Settings dialog skipped: it hangs under -XstartOnFirstThread, which is not "
          + "needed on macOS any more");
      app.setShowSettings(false);
    }
    app.start();
  }

  @Override
  public void simpleInitApp() {
    assetManager.registerLocator(ASSETS_ROOT, ClasspathLocator.class);

    setupLighting();
    setupPhysics();
    createGrassGround();
    createCharacter();
    setupChaseCamera();
    stateManager.attach(new InteractablesState(InteractableLayout.testArea(),
        player::getWorldTranslation,
        animation::playPickUp));

    initKeys();

    final DetailedProfilerState profiler = new DetailedProfilerState();
    profiler.setEnabled(false);
    stateManager.attach(profiler);
  }

  /** Sets up basic scene lighting. */
  public void setupLighting() {
    final DirectionalLight directionalLight = new DirectionalLight();
    directionalLight.setDirection(new Vector3f(-0.5f, -1.0f, -0.5f).normalizeLocal());
    directionalLight.setColor(ColorRGBA.White.mult(1.2f));
    rootNode.addLight(directionalLight);

    final AmbientLight ambient = new AmbientLight();
    ambient.setColor(ColorRGBA.White.mult(0.3f));
    rootNode.addLight(ambient);

    final DirectionalLight shadowSideFill = new DirectionalLight();
    shadowSideFill.setDirection(new Vector3f(0.5f, -0.6f, 0.5f).normalizeLocal());
    shadowSideFill.setColor(ColorRGBA.White.mult(FILL_LIGHT));
    rootNode.addLight(shadowSideFill);
  }

  /**
   * Starts the physics simulation, with a floor under the grass and F7 to show collision shapes.
   */
  public void setupPhysics() {
    stateManager.attach(new BulletAppState());
    stateManager.attach(new PhysicsWorldState());
  }

  /** Creates a large grass ground plane. */
  public void createGrassGround() {
    final Quad groundQuad = new Quad(100f, 100f);
    final Geometry groundGeom = new Geometry("GrassGround", groundQuad);

    final Material grassMat = assetManager.loadMaterial("Materials/GrassGround.j3m");

    grassMat.getTextureParam("DiffuseMap").getTextureValue().setWrap(Texture.WrapMode.Repeat);
    groundQuad.scaleTextureCoordinates(new Vector2f(10f, 10f));

    groundGeom.setMaterial(grassMat);

    groundGeom.rotate(-FastMath.HALF_PI, 0, 0);
    groundGeom.setLocalTranslation(-50, 0, 50);

    rootNode.attachChild(groundGeom);
  }

  /** Create the character. */
  public void createCharacter() {
    player = assetManager.loadModel(MODEL);
    animation = new CharacterAnimationControl(() -> new Motion(climbPhase(), isMoving(),
        held.contains(SPRINT), isPushing(), secondsInAir));
    player.addControl(animation);

    rootNode.attachChild(player);

    playerControl = new BetterCharacterControl(CHARACTER_RADIUS, CHARACTER_HEIGHT,
        CHARACTER_MASS);
    player.addControl(playerControl);
    stateManager.getState(BulletAppState.class, true).getPhysicsSpace().add(playerControl);

    climb = new ClimbControl(this::climbInput);
    player.addControl(climb);
  }

  private ClimbPhase climbPhase() {
    return climb == null ? ClimbPhase.NONE : climb.getPhase();
  }

  private ClimbInput climbInput() {
    final Vector3f keys = movementInput();
    return new ClimbInput(isMoving(), keys.z, keys.x, held.contains(BACKWARD));
  }

  /** Setup the chase camera based on player's location. */
  public void setupChaseCamera() {
    flyCam.setEnabled(false);

    final ChaseCamera chaseCam = new ChaseCamera(cam, player, inputManager) {
      @Override
      protected void rotateCamera(final float value) {
        super.rotateCamera(value * CAM_TURN_FACTOR);
      }

      @Override
      protected void vRotateCamera(final float value) {
        if (held.contains(ADJUST_TILT)) {
          super.vRotateCamera(value * CAM_TILT_FACTOR);
        }
      }
    };
    chaseCam.setSmoothMotion(false);

    chaseCam.setDefaultHorizontalRotation(behindAngle(Vector3f.UNIT_Z));

    chaseCam.setDefaultVerticalRotation(0.2f);
    chaseCam.setMaxVerticalRotation(CAMERA_MAX_TILT);

    chaseCam.setDefaultDistance(6f);
    chaseCam.setLookAtOffset(new Vector3f(0, 1f, 0));

    chaseCam.setDragToRotate(false);
    chaseCam.setTrailingEnabled(false);
  }

  private void initKeys() {
    inputManager.addMapping(FORWARD, new KeyTrigger(KeyInput.KEY_W));
    inputManager.addMapping(BACKWARD, new KeyTrigger(KeyInput.KEY_S));
    inputManager.addMapping(LEFT, new KeyTrigger(KeyInput.KEY_A));
    inputManager.addMapping(RIGHT, new KeyTrigger(KeyInput.KEY_D));
    inputManager.addMapping(SPRINT, new KeyTrigger(KeyInput.KEY_LSHIFT));
    inputManager.addMapping(JUMP, new KeyTrigger(KeyInput.KEY_SPACE));

    inputManager.addMapping(ADJUST_TILT, new MouseButtonTrigger(MouseInput.BUTTON_LEFT));

    inputManager.addListener(actionListener, FORWARD, BACKWARD, LEFT, RIGHT, SPRINT, JUMP,
        ADJUST_TILT);
  }

  private void startJump() {
    if (climb != null && climb.isClimbing()) {
      climb.jump();
    } else if (playerControl != null && animation != null && playerControl.isOnGround()) {
      playerControl.jump();
      animation.playJump();
    }
  }

  private boolean isPushing() {
    boolean pushing = false;
    if (player != null && playerControl != null && isMoving()) {
      final Vector3f rayStart = player.getWorldTranslation().add(0, PUSH_HEIGHT, 0);
      final Vector3f rayEnd = rayStart.add(
          playerControl.getViewDirection().mult(CHARACTER_RADIUS + PUSH_REACH));
      final PhysicsRigidBody self = playerControl.getRigidBody();
      pushing = stateManager.getState(BulletAppState.class, true).getPhysicsSpace()
          .rayTest(rayStart, rayEnd).stream()
          .map(PhysicsRayTestResult::getCollisionObject)
          .anyMatch(hit -> hit instanceof PhysicsRigidBody body && body.isDynamic()
              && !self.equals(body));
    }
    return pushing;
  }

  private boolean isMoving() {
    return movementInput().lengthSquared() > 0;
  }

  private Vector3f movementInput() {
    final Vector3f input = new Vector3f();
    if (held.contains(FORWARD)) {
      input.z += 1;
    }
    if (held.contains(BACKWARD)) {
      input.z -= 1;
    }
    if (held.contains(LEFT)) {
      input.x += 1;
    }
    if (held.contains(RIGHT)) {
      input.x -= 1;
    }
    return input;
  }

  /* default */ static float behindAngle(final Vector3f forward) {
    return FastMath.atan2(-forward.z, -forward.x);
  }

  /* default */ static float turnToward(final float yaw, final float targetYaw,
      final float maxStep) {
    final float delta = FastMath.normalize(targetYaw - yaw, -FastMath.PI, FastMath.PI);
    return yaw + FastMath.clamp(delta, -maxStep, maxStep);
  }

  @Override
  public void simpleUpdate(final float tpf) {
    if (climb != null && climb.isClimbing()) {
      secondsInAir = 0f;
    } else if (playerControl != null) {
      secondsInAir = playerControl.isOnGround() ? 0f : secondsInAir + tpf;
      final Vector3f input = movementInput();
      if (input.lengthSquared() > 0) {
        moveCharacter(playerControl, input, tpf);
      } else {
        playerControl.setWalkDirection(Vector3f.ZERO);
      }
    }
  }

  private void moveCharacter(final BetterCharacterControl control, final Vector3f input,
      final float tpf) {
    final Vector3f camForward = cam.getDirection().clone().setY(0).normalizeLocal();
    final Vector3f camLeft = cam.getLeft().clone().setY(0).normalizeLocal();
    final Vector3f walk = camForward.multLocal(input.z).addLocal(camLeft.multLocal(input.x))
        .normalizeLocal();

    final float speed = held.contains(SPRINT) ? RUN_SPEED * SPRINT_FACTOR : RUN_SPEED;
    control.setWalkDirection(walk.mult(speed));

    final Vector3f facing = control.getViewDirection();
    final float yaw = turnToward(FastMath.atan2(facing.x, facing.z),
        FastMath.atan2(walk.x, walk.z), FACING_TURN_SPEED * tpf);
    control.setViewDirection(
        new Quaternion().fromAngleAxis(yaw, Vector3f.UNIT_Y).mult(Vector3f.UNIT_Z));
  }
}
