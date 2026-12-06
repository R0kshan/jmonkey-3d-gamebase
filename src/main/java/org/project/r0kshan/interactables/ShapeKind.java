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

/** Collision shape built for an interactable from its model. */
public enum ShapeKind {
  BOX {
    @Override
    public CollisionShape create(final Spatial model) {
      return new BoxCollisionShape(halfExtentsOf(model));
    }
  },
  SPHERE {
    @Override
    public CollisionShape create(final Spatial model) {
      return new SphereCollisionShape(halfExtentsOf(model).y);
    }
  },
  CYLINDER {
    @Override
    public CollisionShape create(final Spatial model) {
      return new CylinderCollisionShape(halfExtentsOf(model), PhysicsSpace.AXIS_Y);
    }
  },
  HULL {
    @Override
    public CollisionShape create(final Spatial model) {
      return CollisionShapeFactory.createMergedHullShape(model);
    }
  },
  MESH {
    @Override
    public CollisionShape create(final Spatial model) {
      return CollisionShapeFactory.createMeshShape(model);
    }
  };

  /** Builds the shape for a model that has not been moved, rotated or scaled yet. */
  public abstract CollisionShape create(Spatial model);

  /* default */ static Vector3f halfExtentsOf(final Spatial model) {
    return ((BoundingBox) model.getWorldBound()).getExtent(null);
  }
}
