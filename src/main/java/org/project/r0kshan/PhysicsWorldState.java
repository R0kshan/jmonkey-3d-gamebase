package org.project.r0kshan;

import com.jme3.app.Application;
import com.jme3.bullet.BulletAppState;
import com.jme3.bullet.collision.shapes.PlaneCollisionShape;
import com.jme3.bullet.objects.PhysicsBody;
import com.jme3.bullet.objects.PhysicsRigidBody;
import com.jme3.math.Plane;
import com.jme3.math.Vector3f;
import org.project.r0kshan.input.Subscription;
import org.project.r0kshan.state.GameAppState;

/**
 * The parts of the physics world that belong to no object: a solid, endless floor at height 0 under
 * the grass, and the debug key (F7) that draws every collision shape as a wireframe.
 */
public class PhysicsWorldState extends GameAppState {
  private PhysicsRigidBody floor;
  private Subscription debugToggle;

  /** Creates the state. */
  public PhysicsWorldState() {
    super();
  }

  @Override
  protected void initialize(final Application app) {
    floor = new PhysicsRigidBody(new PlaneCollisionShape(new Plane(Vector3f.UNIT_Y, 0f)),
        PhysicsBody.massForStatic);
    debugToggle = getState(GameControls.class, true)
        .onPress(GameAction.PHYSICS_DEBUG, this::toggleDebug);
  }

  @Override
  protected void cleanup(final Application app) {
    debugToggle.cancel();
  }

  @Override
  protected void onEnable() {
    physicsSpace().orElseThrow().addCollisionObject(floor);
  }

  @Override
  protected void onDisable() {
    physicsSpace().ifPresent(space -> space.removeCollisionObject(floor));
  }

  private void toggleDebug() {
    final BulletAppState bullet = getState(BulletAppState.class, true);
    bullet.setDebugEnabled(!bullet.isDebugEnabled());
  }
}
