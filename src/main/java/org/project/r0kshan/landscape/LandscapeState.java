package org.project.r0kshan.landscape;

import com.jme3.app.Application;
import com.jme3.asset.AssetManager;
import com.jme3.bullet.PhysicsSpace;
import com.jme3.bullet.objects.PhysicsRigidBody;
import com.jme3.material.Material;
import com.jme3.math.ColorRGBA;
import com.jme3.math.Vector3f;
import com.jme3.renderer.queue.RenderQueue;
import com.jme3.scene.Geometry;
import com.jme3.scene.Mesh;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.scene.Spatial.CullHint;
import com.jme3.system.AppSettings;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import jme3tools.optimize.GeometryBatchFactory;
import lombok.extern.log4j.Log4j2;
import org.project.r0kshan.settings.Setting;
import org.project.r0kshan.state.GameAppState;

/**
 * The land of one landscape: its terrain in square patches, solid underfoot, its scenery spread
 * over it, trees and rocks solid too, and an invisible wall along the world's outline. Each patch
 * is drawn or hidden as a whole by its distance from the camera, so the draw distance keeps the
 * number of drawn triangles low wherever the player wanders; the land stays solid underneath
 * hidden patches.
 */
@Log4j2
public class LandscapeState extends GameAppState {
  private static final String GROUND_MATERIAL = "Common/MatDefs/Light/Lighting.j3md";
  private static final int PATCH_CELLS = 32;
  private static final float SINK = 0.15f;

  private final LandscapeShape shape;
  private final AppSettings settings;
  private final Node node = new Node("Landscape");
  private final List<Patch> patches = new ArrayList<>();
  private final List<PhysicsRigidBody> bodies = new ArrayList<>();
  private final Map<String, Spatial> models = new HashMap<>();
  private Heightmap heightmap;

  /** Creates the state for a landscape, drawn as far as the draw distance setting allows. */
  public LandscapeState(final LandscapeShape shape, final AppSettings settings) {
    super();
    this.shape = shape;
    this.settings = settings;
  }

  @Override
  protected void initialize(final Application app) {
    heightmap = Heightmap.generate(shape);
    final int across = (heightmap.getSamples() - 2) / PATCH_CELLS + 1;
    final int middle = PATCH_CELLS / 2;
    final Node[] scenery = new Node[across * across];
    final Material ground = new Material(app.getAssetManager(), GROUND_MATERIAL);
    ground.setBoolean("UseVertexColor", true);
    ground.setBoolean("UseMaterialColors", true);
    ground.setColor("Diffuse", ColorRGBA.White);
    ground.setColor("Ambient", ColorRGBA.White);
    ground.setColor("Specular", ColorRGBA.Black);
    for (int row = 0; row < across; row++) {
      for (int column = 0; column < across; column++) {
        final Node patch = new Node("Patch");
        final Mesh mesh = TerrainMesh.patch(heightmap, column * PATCH_CELLS,
            row * PATCH_CELLS, PATCH_CELLS);
        final Geometry terrain = new Geometry("Terrain", mesh);
        terrain.setMaterial(ground);
        patch.attachChild(terrain);
        bodies.add(Solids.ground(mesh));
        scenery[row * across + column] = new Node("Scenery");
        patch.attachChild(scenery[row * across + column]);
        node.attachChild(patch);
        patches.add(new Patch(patch, new Vector3f(heightmap.eastOf(column * PATCH_CELLS + middle),
            0, heightmap.southOf(row * PATCH_CELLS + middle))));
      }
    }
    final int count = spread(app.getAssetManager(), scenery, across);
    bodies.add(Solids.wall(heightmap));
    models.clear();
    log.info("Landscape {}: {} props", shape.seed(), count);
  }

  /** The land's heights. */
  public Heightmap getHeightmap() {
    return heightmap;
  }

  @Override
  public void update(final float tpf) {
    final Vector3f from = getApplication().getCamera().getLocation();
    final float distance = Setting.DRAW_DISTANCE.meters(settings);
    patches.forEach(patch -> patch.cull(from, distance));
  }

  /** Stands every piece of scenery on its patch, batches each patch, and counts the pieces. */
  private int spread(final AssetManager assets, final Node[] scenery, final int across) {
    final Set<Material> grassMaterials = new HashSet<>();
    final float patchSize = PATCH_CELLS * heightmap.getCellSize();
    int count = 0;
    for (final Scenery kind : Scenery.values()) {
      for (final Prop prop : Scatter.place(heightmap, kind)) {
        final Spatial spatial = place(assets, prop);
        final int column = Math
            .clamp((int) ((prop.east() - heightmap.eastOf(0)) / patchSize), 0, across - 1);
        final int row = Math
            .clamp((int) ((prop.south() - heightmap.southOf(0)) / patchSize), 0, across - 1);
        scenery[row * across + column].attachChild(spatial);
        if (kind == Scenery.GRASS) {
          spatial.depthFirstTraversal(part -> {
            if (part instanceof Geometry geometry) {
              grassMaterials.add(geometry.getMaterial());
            }
          });
        }
        count++;
      }
    }
    batch(scenery, grassMaterials);
    return count;
  }

  /** Merges each patch's geometries into batches, and lets the grass receive but not cast. */
  private void batch(final Node[] scenery, final Set<Material> grassMaterials) {
    for (final Node patch : scenery) {
      GeometryBatchFactory.optimize(patch);
      // Grass casts no shadow: its tufts are too small to see and too many to afford.
      patch.getChildren().forEach(child -> {
        if (child instanceof Geometry geometry
            && grassMaterials.contains(geometry.getMaterial())) {
          geometry.setShadowMode(RenderQueue.ShadowMode.Receive);
        }
      });
    }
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

  /**
   * One square of the land, its terrain and scenery together, drawn or hidden as a whole by its
   * distance from the camera.
   */
  /* default */ record Patch(Node node, Vector3f center) {
    /* default */ void cull(final Vector3f from, final float distance) {
      node.setCullHint(center.distance(from) <= distance ? CullHint.Inherit : CullHint.Always);
    }
  }
}