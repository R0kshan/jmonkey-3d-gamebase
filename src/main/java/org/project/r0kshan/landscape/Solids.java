package org.project.r0kshan.landscape;

import com.jme3.bullet.PhysicsSpace;
import com.jme3.bullet.collision.shapes.CollisionShape;
import com.jme3.bullet.collision.shapes.CylinderCollisionShape;
import com.jme3.bullet.collision.shapes.HullCollisionShape;
import com.jme3.bullet.collision.shapes.MeshCollisionShape;
import com.jme3.bullet.objects.PhysicsBody;
import com.jme3.bullet.objects.PhysicsRigidBody;
import com.jme3.math.FastMath;
import com.jme3.math.Vector3f;
import com.jme3.scene.Geometry;
import com.jme3.scene.Mesh;
import com.jme3.scene.Spatial;
import com.jme3.scene.VertexBuffer;
import com.jme3.util.BufferUtils;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** The static bodies that make a landscape solid: its ground, trees, rocks and outline wall. */
final class Solids {
  private static final float TRUNK_HEIGHT = 4f;
  private static final float GROUND_MARGIN = 0.001f;
  private static final int WALL_SEGMENTS = 256;
  private static final float WALL_BELOW = 150f;
  private static final float WALL_ABOVE = 250f;
  private static final int CORNERS = 3;
  private static final int SEGMENT_TRIANGLES = 2;

  private Solids() {
    // Intentionally empty
  }

  /** The ground under one terrain patch. */
  /* default */ static PhysicsRigidBody ground(final Mesh terrain) {
    final MeshCollisionShape shape = new MeshCollisionShape(terrain);
    shape.setMargin(GROUND_MARGIN);
    return staticBody(shape, Vector3f.ZERO);
  }

  /** The body that blocks the player at a piece of scenery standing at its base, if any. */
  /* default */ static Optional<PhysicsRigidBody> obstacle(final Prop prop, final Spatial spatial,
      final Vector3f base) {
    return switch (prop.kind().getObstacle()) {
      case TRUNK -> Optional.of(staticBody(trunk(prop), base.add(0, TRUNK_HEIGHT / 2, 0)));
      case ROCK -> Optional.of(staticBody(rock(spatial, base), base));
      case NONE -> Optional.empty();
    };
  }

  /** An invisible wall all along the world's outline, from far below the land to far above. */
  /* default */ static PhysicsRigidBody wall(final Heightmap heightmap) {
    return staticBody(new MeshCollisionShape(outlineWall(heightmap)), Vector3f.ZERO);
  }

  private static CollisionShape trunk(final Prop prop) {
    final float radius = prop.kind().getTrunkRadius() * prop.scale();
    return new CylinderCollisionShape(new Vector3f(radius, TRUNK_HEIGHT / 2, radius),
        PhysicsSpace.AXIS_Y);
  }

  private static CollisionShape rock(final Spatial spatial, final Vector3f base) {
    spatial.updateGeometricState();
    final List<Float> points = new ArrayList<>();
    spatial.depthFirstTraversal(child -> {
      if (child instanceof Geometry geometry) {
        final FloatBuffer positions = geometry.getMesh().getFloatBuffer(VertexBuffer.Type.Position);
        final Vector3f point = new Vector3f();
        for (int index = 0; index < positions.limit(); index += CORNERS) {
          point.set(positions.get(index), positions.get(index + 1), positions.get(index + 2));
          geometry.localToWorld(point, point).subtractLocal(base);
          points.add(point.x);
          points.add(point.y);
          points.add(point.z);
        }
      }
    });
    final float[] hull = new float[points.size()];
    for (int index = 0; index < hull.length; index++) {
      hull[index] = points.get(index);
    }
    return new HullCollisionShape(hull);
  }

  private static Mesh outlineWall(final Heightmap heightmap) {
    final FloatBuffer positions = BufferUtils.createVector3Buffer(WALL_SEGMENTS * 2);
    for (int segment = 0; segment < WALL_SEGMENTS; segment++) {
      final float angle = segment * FastMath.TWO_PI / WALL_SEGMENTS;
      final float radius = heightmap.outlineRadius(angle);
      final float east = radius * FastMath.cos(angle);
      final float south = radius * FastMath.sin(angle);
      positions.put(east).put(-WALL_BELOW).put(south);
      positions.put(east).put(WALL_ABOVE).put(south);
    }
    final IntBuffer indices =
        BufferUtils.createIntBuffer(WALL_SEGMENTS * SEGMENT_TRIANGLES * CORNERS);
    for (int segment = 0; segment < WALL_SEGMENTS; segment++) {
      final int bottom = segment * 2;
      final int nextBottom = (segment + 1) % WALL_SEGMENTS * 2;
      indices.put(bottom).put(bottom + 1).put(nextBottom + 1);
      indices.put(bottom).put(nextBottom + 1).put(nextBottom);
    }
    final Mesh wall = new Mesh();
    wall.setBuffer(VertexBuffer.Type.Position, CORNERS, positions);
    wall.setBuffer(VertexBuffer.Type.Index, CORNERS, indices);
    wall.updateBound();
    return wall;
  }

  private static PhysicsRigidBody staticBody(final CollisionShape shape,
      final Vector3f location) {
    final PhysicsRigidBody body = new PhysicsRigidBody(shape, PhysicsBody.massForStatic);
    body.setPhysicsLocation(location);
    return body;
  }
}
