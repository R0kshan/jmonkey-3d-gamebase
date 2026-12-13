package org.project.r0kshan.interactables;

import com.jme3.bullet.control.RigidBodyControl;
import com.jme3.scene.Spatial;
import java.util.Optional;

/**
 * A kind of object a game places in its world, such as a crate or a coin: its model, how it takes
 * part in the world and, for a solid one, its physics. A game lists its own, usually as an enum.
 */
public interface InteractableType {
  /** Name of the object, also given to its spatial. */
  String getModelName();

  /** Path of the object's model for the asset manager. */
  String getAssetPath();

  /** How the object takes part in the world. */
  InteractableKind getKind();

  /** The collision shape built from the model; a mesh, which suits static objects, by default. */
  default ShapeKind getShape() {
    return ShapeKind.MESH;
  }

  /** The mass in kilograms of a dynamic object; static objects have none. */
  default float getMass() {
    return 0f;
  }

  /** How much it bounces, from 0 (none) to 1. */
  default float getRestitution() {
    return 0f;
  }

  /** Builds the rigid body for a solid object, from its model; none for the others. */
  default Optional<RigidBodyControl> createBody(final Spatial model) {
    Optional<RigidBodyControl> body = Optional.empty();
    if (getKind().isSolid()) {
      final RigidBodyControl control = new RigidBodyControl(getShape().create(model), getMass());
      control.setRestitution(getRestitution());
      body = Optional.of(control);
    }
    return body;
  }
}
