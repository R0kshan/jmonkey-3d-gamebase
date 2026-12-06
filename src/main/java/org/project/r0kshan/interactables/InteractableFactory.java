package org.project.r0kshan.interactables;

import com.jme3.asset.AssetManager;
import com.jme3.bounding.BoundingBox;
import com.jme3.bullet.control.RigidBodyControl;
import com.jme3.math.Quaternion;
import com.jme3.math.Vector3f;
import com.jme3.scene.Spatial;
import java.util.Optional;
import org.project.r0kshan.climb.Climbable;

/**
 * Builds interactables: loads the model, gives solid interactables a rigid body, and puts them in
 * place.
 */
public final class InteractableFactory {
  private InteractableFactory() {
    // Intentionally empty
  }

  /** Builds one interactable. */
  public static Spatial create(final AssetManager assets, final Placement placement) {
    final InteractableType type = placement.type();
    final Spatial model = assets.loadModel(type.getAssetPath());
    model.setName(type.getModelName());
    if (type.getKind() == InteractableKind.CLIMBING_WALL) {
      Climbable.markWall(model);
    } else if (type.getKind().isClimbable()) {
      Climbable.mark(model);
    }
    model.updateGeometricState();
    final float halfHeight = ((BoundingBox) model.getWorldBound()).getYExtent();
    final Optional<RigidBodyControl> body = type.createBody(model);

    model.setLocalTranslation(placement.positionX(),
        type.getKind().originHeight(placement.baseHeight(), halfHeight), placement.positionZ());
    model.setLocalRotation(new Quaternion().fromAngleAxis(placement.yaw(), Vector3f.UNIT_Y));
    body.ifPresent(model::addControl);
    return model;
  }
}
