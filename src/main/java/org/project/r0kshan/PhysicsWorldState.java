package org.project.r0kshan;

import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.bullet.BulletAppState;
import com.jme3.bullet.PhysicsSpace;
import com.jme3.bullet.collision.shapes.PlaneCollisionShape;
import com.jme3.bullet.objects.PhysicsBody;
import com.jme3.bullet.objects.PhysicsRigidBody;
import com.jme3.input.InputManager;
import com.jme3.input.KeyInput;
import com.jme3.input.controls.ActionListener;
import com.jme3.input.controls.KeyTrigger;
import com.jme3.math.Plane;
import com.jme3.math.Vector3f;

/**
 * The parts of the physics world that belong to no object: a solid, endless floor at height 0 under
 * the grass, and the F7 key that draws every collision shape as a wireframe.
 */
public class PhysicsWorldState extends BaseAppState {
  private static final String TOGGLE_DEBUG = "TogglePhysicsDebug";

  private final ActionListener debugToggle = (name, isPressed, tpf) -> {
    if (isPressed) {
      final BulletAppState bullet = getState(BulletAppState.class, true);
      bullet.setDebugEnabled(!bullet.isDebugEnabled());
    }
  };
  private PhysicsRigidBody floor;

  /** Creates the state. */
  public PhysicsWorldState() {
    super();
  }

  @Override
  protected void initialize(final Application app) {
    floor = new PhysicsRigidBody(new PlaneCollisionShape(new Plane(Vector3f.UNIT_Y, 0f)),
        PhysicsBody.massForStatic);
  }

  @Override
  protected void cleanup(final Application app) {
    // Intentionally empty
  }

  @Override
  protected void onEnable() {
    physicsSpace().addCollisionObject(floor);
    final InputManager input = getApplication().getInputManager();
    input.addMapping(TOGGLE_DEBUG, new KeyTrigger(KeyInput.KEY_F7));
    input.addListener(debugToggle, TOGGLE_DEBUG);
  }

  @Override
  protected void onDisable() {
    final PhysicsSpace space = physicsSpace();
    if (space != null) {
      space.removeCollisionObject(floor);
    }
    final InputManager input = getApplication().getInputManager();
    input.removeListener(debugToggle);
    input.deleteMapping(TOGGLE_DEBUG);
  }

  private PhysicsSpace physicsSpace() {
    final BulletAppState bullet = getState(BulletAppState.class);
    return bullet == null ? null : bullet.getPhysicsSpace();
  }
}
