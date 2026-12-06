package org.project.r0kshan.interactables;

import com.jme3.bounding.BoundingBox;
import com.jme3.bullet.PhysicsSpace;
import com.jme3.bullet.collision.shapes.BoxCollisionShape;
import com.jme3.bullet.collision.shapes.CollisionShape;
import com.jme3.bullet.collision.shapes.CylinderCollisionShape;
import com.jme3.bullet.collision.shapes.SphereCollisionShape;
import com.jme3.bullet.util.CollisionShapeFactory;
import com.jme3.math.Vector3f;
import com.jme3.scene.Spatial;

/**
 * Collision shape built for an interactable from its model.
 *
 * <p>Primitive shapes (box, sphere, cylinder) are sized from the model's bounding box and are
 * centred on the body, so they only suit models centred on their origin: the dynamic interactables.
 * Bullet handles primitives far faster and more reliably than meshes for moving bodies.
 */
public enum ShapeKind {
  /** Box matching the model's bounding box. */
  BOX {
    @Override
    public CollisionShape create(final Spatial model) {
      return new BoxCollisionShape(halfExtentsOf(model));
    }
  },
  /** Sphere as tall as the model. */
  SPHERE {
    @Override
    public CollisionShape create(final Spatial model) {
      return new SphereCollisionShape(halfExtentsOf(model).y);
    }
  },
  /** Upright cylinder matching the model's bounding box. */
  CYLINDER {
    @Override
    public CollisionShape create(final Spatial model) {
      return new CylinderCollisionShape(halfExtentsOf(model), PhysicsSpace.AXIS_Y);
    }
  },
  /** Convex hull around all the model's vertices: irregular shapes that move, like boulders. */
  HULL {
    @Override
    public CollisionShape create(final Spatial model) {
      return CollisionShapeFactory.createMergedHullShape(model);
    }
  },
  /** The model's exact triangles. Accurate, but only for interactables that never move. */
  MESH {
    @Override
    public CollisionShape create(final Spatial model) {
      return CollisionShapeFactory.createMeshShape(model);
    }
  };

  /**
   * Builds the shape for a model that has not been moved, rotated or scaled yet.
   *
   * @param model the interactable's model, with an up-to-date bounding volume
   * @return a new collision shape
   */
  public abstract CollisionShape create(Spatial model);

  /* default */ static Vector3f halfExtentsOf(final Spatial model) {
    return ((BoundingBox) model.getWorldBound()).getExtent(null);
  }
}
