package org.project.r0kshan;

import com.jme3.app.Application;
import com.jme3.bullet.BulletAppState;
import org.project.r0kshan.input.Subscription;
import org.project.r0kshan.state.GameAppState;

/** The physics debug key (F7), which draws every collision shape as a wireframe. */
public class PhysicsWorldState extends GameAppState {
  private Subscription debugToggle;

  /** Creates the state. */
  public PhysicsWorldState() {
    super();
  }

  @Override
  protected void initialize(final Application app) {
    debugToggle = getState(GameControls.class, true)
        .onPress(GameAction.PHYSICS_DEBUG, this::toggleDebug);
  }

  @Override
  protected void cleanup(final Application app) {
    debugToggle.cancel();
  }

  @Override
  protected void onEnable() {
    // The debug key works whenever the game runs
  }

  @Override
  protected void onDisable() {
    // The debug key works whenever the game runs
  }

  private void toggleDebug() {
    final BulletAppState bullet = getState(BulletAppState.class, true);
    bullet.setDebugEnabled(!bullet.isDebugEnabled());
  }
}
