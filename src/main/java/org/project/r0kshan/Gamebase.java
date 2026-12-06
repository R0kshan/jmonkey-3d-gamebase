package org.project.r0kshan;

import com.jme3.app.DebugKeysAppState;
import com.jme3.app.DetailedProfilerState;
import com.jme3.app.FlyCamAppState;
import com.jme3.app.SimpleApplication;
import com.jme3.app.StatsAppState;
import com.jme3.asset.plugins.ClasspathLocator;
import com.jme3.asset.plugins.FileLocator;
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
import java.net.URISyntaxException;
import java.nio.file.Path;
import java.nio.file.Paths;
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
// ponytail: entry class wires the whole scene and the controls; split into AppStates when
// it grows
@SuppressWarnings({"PMD.ExcessiveImports", "PMD.TooManyMethods"})
public class Gamebase extends SimpleApplication {

  private static final String TITLE = "Gamebase";
  private static final String ASSETS_PATH = "src/main/resources/assets";
  // Action-game controls (Elden Ring / Skyrim style): mouse always looks, WASD moves
  // relative to the camera. Key codes are physical positions (W = Z on AZERTY).
  private static final String FORWARD = "Forward";
  private static final String BACKWARD = "Backward";
  private static final String LEFT = "Left";
  private static final String RIGHT = "Right";
  private static final String SPRINT = "Sprint";
  private static final String JUMP = "Jump";
  private static final String ADJUST_TILT = "AdjustTilt"; // left mouse held: tilt follows mouse

  // Low-poly mannequin made by tools/blender/generate_mannequin.py. Another model works if its
  // clips are named as in CharacterClip (the old Models/Humanoid one names them differently).
  private static final String MODEL = "Models/Mannequin/Mannequin.glb";

  // Metres per second: a jog, about 9.6 m/s when sprinting. Physics makes speed real now:
  // much faster and the character launches off ramps and sends crates flying.
  private static final float MOVE_SPEED = 6f;
  private static final float SPRINT_FACTOR = 1.6f;
  // Max character turn rate (radians/second). A constant rate, unlike easing, keeps up
  // exactly with any mouse turn slower than this; S still turns around in a sixth of a second.
  private static final float FACING_TURN_SPEED = 6 * FastMath.PI;
  // Camera turn speed per mouse movement (ChaseCamera default is 1): raise it to turn more
  // for the same hand movement
  private static final float CAM_TURN_FACTOR = 5f;
  // Camera tilt speed while left click is held (ChaseCamera default is 1)
  private static final float CAM_TILT_FACTOR = 0.5f;
  private static final float CAMERA_MAX_TILT = 60f * FastMath.DEG_TO_RAD;
  // Character collision capsule, in metres and kilograms: the model is about 1.7 m tall
  private static final float CHARACTER_RADIUS = 0.4f;
  private static final float CHARACTER_HEIGHT = 1.7f;
  private static final float CHARACTER_MASS = 80f;
  // Brightness of the fill light on faces turned away from the sun (the sun is 1.2)
  private static final float FILL_LIGHT = 0.45f;
  // How far in front of the character's surface a movable interactable counts as being pushed
  private static final float PUSH_REACH = 0.35f;
  // Height of the push check above the feet: about the hands in the push pose
  private static final float PUSH_HEIGHT = 0.9f;

  private Spatial player;
  private BetterCharacterControl playerControl;
  private CharacterAnimationControl animation;
  private ClimbControl climb;
  // Seconds since the character last stood on something
  private float airTime;

  // Names of the mappings currently held down
  private final Set<String> held = new HashSet<>();
  private final ActionListener actionListener = (name, isPressed, tpf) -> {
    if (isPressed) {
      held.add(name);
    } else {
      held.remove(name);
    }
    // One jump per press, not while held
    if (JUMP.equals(name) && isPressed) {
      startJump();
    }
  };

  /**
   * Constructor for the main class.
   */
  public Gamebase() {
    super(new StatsAppState(), new FlyCamAppState(), new AudioListenerState(),
        new DebugKeysAppState());
  }
  
  /**
   * Main.
   *
   * @param args main arguments
   */
  // AppSettings extends HashMap, but jME's API requires that exact type
  @SuppressWarnings("PMD.LooseCoupling")
  public static void main(String[] args) {
    final boolean macOs = System.getProperty("os.name").startsWith("Mac");
    // macOS sets this variable when the JVM runs with -XstartOnFirstThread
    final boolean firstThread = macOs && System.getenv(
        "JAVA_STARTED_ON_FIRST_THREAD_" + ProcessHandle.current().pid()) != null;
    // LWJGL3 on macOS normally needs -XstartOnFirstThread, which deadlocks the AWT settings
    // dialog. The async GLFW build runs the window off the first thread, so both work.
    if (macOs && !firstThread) {
      Configuration.GLFW_LIBRARY_NAME.set("glfw_async");
    }

    // The dialog saves the player's choices under the title on OK; load them back here
    final AppSettings settings = new AppSettings(true);
    settings.setTitle(TITLE);
    try {
      settings.load(TITLE);
    } catch (BackingStoreException e) {
      log.warn("Could not load saved settings, using defaults: {}", e.getMessage());
    }

    final Gamebase app = new Gamebase();
    app.setSettings(settings);
    if (firstThread) {
      log.warn("Settings dialog skipped: it hangs under -XstartOnFirstThread, which is not "
          + "needed on macOS any more");
      app.setShowSettings(false);
    }
    app.start();
  }

  @Override
  public void simpleInitApp() {


    final Path classesDir;
    try {
      classesDir = Paths.get(
          Gamebase.class.getProtectionDomain().getCodeSource().getLocation().toURI()
      );
    } catch (URISyntaxException e) {
      log.fatal("Failed to resolve asset path: {}", e.getMessage());
      // Tells jME to shut down the display and exit the main loop cleanly
      this.stop();
      return;
    }

    // target/classes (or the jar) sits two levels below the module root
    final Path moduleRoot = classesDir.resolve("../..").normalize();

    final String assetsPath = moduleRoot.resolve(ASSETS_PATH).toString();
    assetManager.registerLocator(assetsPath, FileLocator.class);
    assetManager.registerLocator(assetsPath, ClasspathLocator.class);

    setupLighting();
    setupPhysics();
    createGrassGround();
    createCharacter();
    setupChaseCamera();
    stateManager.attach(new InteractablesState(InteractableLayout.testArea(),
        player::getWorldTranslation,
        animation::playPickUp));

    initKeys();

    // Per-frame timings for update, render and each app state/viewport; F6 toggles it
    final DetailedProfilerState profiler = new DetailedProfilerState();
    profiler.setEnabled(false);
    stateManager.attach(profiler);

  }

  /**
   * Sets up basic scene lighting.
   * Necessary to avoid black screen.
   */
  public void setupLighting() {
    // Add directional light (like sun)
    final DirectionalLight directionalLight = new DirectionalLight();
    directionalLight.setDirection(new Vector3f(-0.5f, -1.0f, -0.5f).normalizeLocal());
    directionalLight.setColor(ColorRGBA.White.mult(1.2f));  // Bright white light
    rootNode.addLight(directionalLight);

    // Add ambient light for overall brightness
    final AmbientLight ambient = new AmbientLight();
    ambient.setColor(ColorRGBA.White.mult(0.3f));  // Subtle ambient
    rootNode.addLight(ambient);

    // glTF models use PBR materials, which ignore ambient light: without this weaker light
    // from the opposite side, every face turned away from the sun is pure black
    final DirectionalLight fill = new DirectionalLight();
    fill.setDirection(new Vector3f(0.5f, -0.6f, 0.5f).normalizeLocal());
    fill.setColor(ColorRGBA.White.mult(FILL_LIGHT));
    rootNode.addLight(fill);
  }

  /**
   * Starts the physics simulation, with a floor under the grass and F7 to show collision
   * shapes.
   */
  public void setupPhysics() {
    stateManager.attach(new BulletAppState());
    stateManager.attach(new PhysicsWorldState());
  }

  /**
   * Creates a large grass ground plane.
   */
  public void createGrassGround() {

    // Create the Geometry for a grass terrain of 100x100 units
    final Quad groundQuad = new Quad(100f, 100f);
    final Geometry groundGeom = new Geometry("GrassGround", groundQuad);

    // Load the Material instance (.j3m)
    final Material grassMat = assetManager.loadMaterial("Materials/GrassGround.j3m");

    // Texture Tiling : without tiling one blade of grass will stretch across the whole floor
    // This repeats the texture 10 times in both directions.
    grassMat.getTextureParam("DiffuseMap").getTextureValue().setWrap(Texture.WrapMode.Repeat);
    groundQuad.scaleTextureCoordinates(new Vector2f(10f, 10f));

    groundGeom.setMaterial(grassMat);

    // Position it
    // Quads are vertical by default, rotate it -90 degrees on the X-axis to lay it flat
    groundGeom.rotate(-FastMath.HALF_PI, 0, 0);
    groundGeom.setLocalTranslation(-50, 0, 50); // Center it


    rootNode.attachChild(groundGeom);
  }

  /**
   * Create the character.
   */
  public void createCharacter() {
    player = assetManager.loadModel(MODEL);
    // Animations follow what the character is doing, read fresh every frame
    animation = new CharacterAnimationControl(() -> new Motion(climbPhase(), isMoving(),
        held.contains(SPRINT), isPushingProp(), airTime));
    player.addControl(animation);

    rootNode.attachChild(player);

    // Walks, jumps and collides with the interactables; it moves the model, which keeps its
    // rotation as the starting view direction
    playerControl = new BetterCharacterControl(CHARACTER_RADIUS, CHARACTER_HEIGHT,
        CHARACTER_MASS);
    player.addControl(playerControl);
    stateManager.getState(BulletAppState.class, true).getPhysicsSpace().add(playerControl);

    // Grabs ledges the character runs or jumps into; needs the physics control added first
    climb = new ClimbControl(this::climbInput);
    player.addControl(climb);
  }

  private ClimbPhase climbPhase() {
    return climb == null ? ClimbPhase.NONE : climb.getPhase();
  }

  /** Forward and back climb walls; left and right move sideways; back lets go of a ledge. */
  private ClimbInput climbInput() {
    // Movement input: z is forward (+1) or back (-1), x is left (+1) or right (-1)
    final Vector3f keys = movementInput();
    return new ClimbInput(isMoving(), keys.z, keys.x, held.contains(BACKWARD));
  }

  /**
   * Setup the chase camera based on player's location.
   */
  public void setupChaseCamera() {
    flyCam.setEnabled(false);

    // ChaseCamera shares one speed for turning and tilting; scale each on its own
    final ChaseCamera chaseCam = new ChaseCamera(cam, player, inputManager) {
      @Override
      protected void rotateCamera(final float value) {
        super.rotateCamera(value * CAM_TURN_FACTOR);
      }

      @Override
      protected void vRotateCamera(final float value) {
        // Tilt stays at its default angle unless the player holds left click to adjust it
        if (held.contains(ADJUST_TILT)) {
          super.vRotateCamera(value * CAM_TILT_FACTOR);
        }
      }
    };
    // No smooth motion: it lerps the distance back slowly, so the camera lags and drifts
    // away while the character runs. Off, it stays at the exact distance every frame.
    chaseCam.setSmoothMotion(false);

    // 1. Horizontal Rotation: start right behind the character
    chaseCam.setDefaultHorizontalRotation(behindAngle(forwardOf(player)));

    // 2. Vertical Rotation:
    // This tilts the camera down so you are looking from slightly above.
    // 0.3f to 0.5f is usually a good "over the shoulder" angle.
    chaseCam.setDefaultVerticalRotation(0.2f);
    chaseCam.setMaxVerticalRotation(CAMERA_MAX_TILT); // default 90 degrees looks straight down

    // 3. Distance and Offsets
    chaseCam.setDefaultDistance(6f);
    chaseCam.setLookAtOffset(new Vector3f(0, 1f, 0)); // Look at head/shoulders

    // 4. Mouse always looks around, no button needed; this also hides the cursor.
    // Trailing is off: the camera stays where the mouse put it when the character turns.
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
    // On a ledge, the jump key pulls up onto it; on the ground it jumps, never in mid-air
    if (climb != null && climb.isClimbing()) {
      climb.jump();
    } else if (playerControl != null && animation != null && playerControl.isOnGround()) {
      playerControl.jump();
      animation.playJump();
    }
  }

  /** Whether the character is moving into a movable interactable right in front of it. */
  private boolean isPushingProp() {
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

  /** Held movement keys as x = left, z = forward, relative to the camera. */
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

  /** Character facing on the ground plane (models face +Z). */
  private static Vector3f forwardOf(final Spatial spatial) {
    return spatial.getLocalRotation().mult(Vector3f.UNIT_Z).setY(0).normalizeLocal();
  }

  /**
   * ChaseCamera horizontal angle that puts the camera behind a character facing forward.
   * ChaseCamera places the camera at (cos a, sin a) on the XZ plane around the target.
   */
  /* default */ static float behindAngle(final Vector3f forward) {
    return FastMath.atan2(-forward.z, -forward.x);
  }

  /** Steps a yaw angle toward a target the short way round, by at most maxStep radians. */
  /* default */ static float turnToward(final float yaw, final float targetYaw,
      final float maxStep) {
    final float delta = FastMath.normalize(targetYaw - yaw, -FastMath.PI, FastMath.PI);
    return yaw + FastMath.clamp(delta, -maxStep, maxStep);
  }

  @Override
  public void simpleUpdate(final float tpf) {
    if (climb != null && climb.isClimbing()) {
      // The climb control moves the character while it is on a ledge
      airTime = 0f;
    } else if (playerControl != null) {
      airTime = playerControl.isOnGround() ? 0f : airTime + tpf;
      final Vector3f input = movementInput();
      if (input.lengthSquared() > 0) {
        moveCharacter(playerControl, input, tpf);
      } else {
        playerControl.setWalkDirection(Vector3f.ZERO);
      }
    }
  }

  /**
   * Runs the character along the held direction, relative to the camera. The physics control
   * moves it, so it stops against walls and pushes interactables. Takes the control as a parameter
   * because simpleUpdate has already checked that it isn't null.
   */
  private void moveCharacter(final BetterCharacterControl control, final Vector3f input,
      final float tpf) {
    // 1. Camera directions on the ground plane, so looking up or down doesn't lift the run
    final Vector3f camForward = cam.getDirection().clone().setY(0).normalizeLocal();
    final Vector3f camLeft = cam.getLeft().clone().setY(0).normalizeLocal();
    final Vector3f walk = camForward.multLocal(input.z).addLocal(camLeft.multLocal(input.x))
        .normalizeLocal();

    // 2. Run that way; S turns the character around toward the camera
    final float speed = held.contains(SPRINT) ? MOVE_SPEED * SPRINT_FACTOR : MOVE_SPEED;
    control.setWalkDirection(walk.mult(speed));

    // 3. Turn smoothly to face the run direction
    final Vector3f facing = control.getViewDirection();
    final float yaw = turnToward(FastMath.atan2(facing.x, facing.z),
        FastMath.atan2(walk.x, walk.z), FACING_TURN_SPEED * tpf);
    control.setViewDirection(
        new Quaternion().fromAngleAxis(yaw, Vector3f.UNIT_Y).mult(Vector3f.UNIT_Z));
  }
}
