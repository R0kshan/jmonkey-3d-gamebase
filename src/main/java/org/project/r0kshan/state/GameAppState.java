package org.project.r0kshan.state;

import com.jme3.app.SimpleApplication;
import com.jme3.app.state.BaseAppState;
import com.jme3.bullet.BulletAppState;
import com.jme3.bullet.PhysicsSpace;
import com.jme3.scene.Node;
import java.util.Optional;

/**
 * An app state of this game, attached to a {@link SimpleApplication}, with the scene and physics
 * the states share.
 */
public abstract class GameAppState extends BaseAppState {
  /** Creates the state. */
  protected GameAppState() {
    super();
  }

  /** The 3D scene. */
  protected Node rootNode() {
    return ((SimpleApplication) getApplication()).getRootNode();
  }

  /** The 2D overlay drawn on top of the scene. */
  protected Node guiNode() {
    return ((SimpleApplication) getApplication()).getGuiNode();
  }

  /** The physics space, gone once the physics state has been detached. */
  protected Optional<PhysicsSpace> physicsSpace() {
    return Optional.ofNullable(getState(BulletAppState.class))
        .map(BulletAppState::getPhysicsSpace);
  }
}
