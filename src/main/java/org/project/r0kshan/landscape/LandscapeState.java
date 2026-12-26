package org.project.r0kshan.landscape;

import com.jme3.app.Application;
import com.jme3.asset.AssetManager;
import com.jme3.bullet.PhysicsSpace;
import com.jme3.bullet.objects.PhysicsRigidBody;
import com.jme3.material.Material;
import com.jme3.math.ColorRGBA;
import com.jme3.math.Vector3f;
import com.jme3.scene.Geometry;
import com.jme3.scene.Mesh;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import jme3tools.optimize.GeometryBatchFactory;
import lombok.extern.log4j.Log4j2;
import org.project.r0kshan.state.GameAppState;

/**
 * The land of one landscape: its terrain in square patches, solid underfoot, its scenery spread
 * over it, trees and rocks solid too, and an invisible wall along the world's outline.
 */
@Log4j2
public class LandscapeState extends GameAppState {
  private static final String GROUND_MATERIAL = "Common/MatDefs/Light/Lighting.j3md";
  private static final int PATCH_CELLS = 32;
  private static final float SINK = 0.15f;

  private final LandscapeShape shape;
  private final Node node = new Node("Landscape");
  private final List<PhysicsRigidBody> bodies = new ArrayList<>();
  private final Map<String, Spatial> models = new HashMap<>();
  private Heightmap heightmap;

  /** Creates the state for a landscape. */
  public LandscapeState(final LandscapeShape shape) {
    super();
    this.shape = shape;
  }

  @Override
  protected void initialize(final Application app) {
    heightmap = Heightmap.generate(shape);
    final int patches = (heightmap.getSamples() - 2) / PATCH_CELLS + 1;
    final Node[] scenery = new Node[patches * patches];
    final Material ground = groundMaterial(app.getAssetManager());
    for (int row = 0; row < patches; row++) {
      for (int column = 0; column < patches; column++) {
        addTerrain(ground, column, row);
        scenery[row * patches + column] = new Node("Scenery");
      }
    }
    int count = 0;
    for (final Scenery kind : Scenery.values()) {
      for (final Prop prop : Scatter.place(heightmap, kind)) {
        scenery[patchOf(prop, patches)].attachChild(place(app.getAssetManager(), prop));
        count++;
      }
    }
    for (final Node patch : scenery) {
      GeometryBatchFactory.optimize(patch);
      node.attachChild(patch);
    }
    bodies.add(Solids.wall(heightmap));
    models.clear();
    log.info("Landscape {}: {} props", shape.seed(), count);
  }

  /** The land's heights. */
  public Heightmap getHeightmap() {
    return heightmap;
  }

  private static Material groundMaterial(final AssetManager assets) {
    final Material material = new Material(assets, GROUND_MATERIAL);
    material.setBoolean("UseVertexColor", true);
    material.setBoolean("UseMaterialColors", true);
    material.setColor("Diffuse", ColorRGBA.White);
    material.setColor("Ambient", ColorRGBA.White);
    material.setColor("Specular", ColorRGBA.Black);
    return material;
  }

  private void addTerrain(final Material ground, final int column, final int row) {
    final Mesh mesh = TerrainMesh.patch(heightmap, column * PATCH_CELLS, row * PATCH_CELLS,
        PATCH_CELLS);
    final Geometry terrain = new Geometry("Terrain", mesh);
    terrain.setMaterial(ground);
    node.attachChild(terrain);
    bodies.add(Solids.ground(mesh));
  }

  private int patchOf(final Prop prop, final int patches) {
    final float patchSize = PATCH_CELLS * heightmap.getCellSize();
    final int column = (int) ((prop.east() - heightmap.eastOf(0)) / patchSize);
    final int row = (int) ((prop.south() - heightmap.southOf(0)) / patchSize);
    return Math.clamp(row, 0, patches - 1) * patches + Math.clamp(column, 0, patches - 1);
  }

  private Spatial place(final AssetManager assets, final Prop prop) {
    final Spatial spatial = models.computeIfAbsent(prop.model(), assets::loadModel)
        .clone(false);
    final Vector3f base = prop.base().subtractLocal(0, SINK * prop.scale(), 0);
    spatial.setLocalTranslation(base);
    spatial.rotate(0, prop.yaw(), 0);
    spatial.setLocalScale(prop.scale());
    Solids.obstacle(prop, spatial, base).ifPresent(bodies::add);
    return spatial;
  }

  @Override
  protected void cleanup(final Application app) {
    // Intentionally empty
  }

  @Override
  protected void onEnable() {
    rootNode().attachChild(node);
    final PhysicsSpace space = physicsSpace().orElseThrow();
    bodies.forEach(space::addCollisionObject);
  }

  @Override
  protected void onDisable() {
    physicsSpace().ifPresent(space -> bodies.forEach(space::removeCollisionObject));
    node.removeFromParent();
  }
}
