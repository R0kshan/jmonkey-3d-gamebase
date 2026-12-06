package org.project.r0kshan.props;

import com.jme3.asset.AssetManager;
import com.jme3.bounding.BoundingBox;
import com.jme3.bullet.control.RigidBodyControl;
import com.jme3.math.Quaternion;
import com.jme3.math.Vector3f;
import com.jme3.scene.Spatial;
import java.util.Optional;
import org.project.r0kshan.climb.Climbable;

/**
 * Builds props: loads the model, gives solid props a rigid body, and puts them in place.
 */
public final class PropFactory {

  private PropFactory() {
    // Static factory only
  }

  /**
   * Builds one prop. Solid props carry a {@link RigidBodyControl}; add the spatial to a
   * {@code PhysicsSpace} (for example with {@code addAll}) to make it collide.
   *
   * @param assets the asset manager that loads the model
   * @param placement which prop and where
   * @return the prop's spatial, named after its model and not attached to any node
   */
  public static Spatial create(final AssetManager assets, final PropPlacement placement) {
    final PropType type = placement.type();
    final Spatial model = assets.loadModel(type.getAssetPath());
    model.setName(type.getModelName());
    if (type.getKind() == PropKind.CLIMBING_WALL) {
      Climbable.markWall(model);
    } else if (type.getKind().isClimbable()) {
      Climbable.mark(model);
    }
    model.updateGeometricState();
    // Measure and build the shape before moving the model: both read its bounds
    final float halfHeight = ((BoundingBox) model.getWorldBound()).getYExtent();
    final Optional<RigidBodyControl> body = type.createBody(model);

    model.setLocalTranslation(placement.positionX(),
        type.getKind().originHeight(placement.baseHeight(), halfHeight), placement.positionZ());
    model.setLocalRotation(new Quaternion().fromAngleAxis(placement.yaw(), Vector3f.UNIT_Y));
    // A body takes its spatial's position when added, so add it once the model is in place
    body.ifPresent(model::addControl);
    return model;
  }
}
