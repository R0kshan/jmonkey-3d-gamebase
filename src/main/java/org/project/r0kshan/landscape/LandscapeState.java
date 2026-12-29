package org.project.r0kshan.landscape;

import com.jme3.app.Application;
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
 * over it, trees and rocks solid too, and an invisible wall along the world's outline. Patches are
 * streamed: built as the camera nears them and dropped as it leaves, at most one per frame, so the
 * draw distance bounds the drawn triangles and the memory. Within the draw distance plus a margin
 * the land stays solid, also under the patches too far to be drawn; only beyond that margin is it
 * dropped, far out of sight and reach.
 */
@Log4j2
public class LandscapeState extends GameAppState {
  private static final String GROUND_MATERIAL = "Common/MatDefs/Light/Lighting.j3md";
  private static final float PATCH_METRES = 64f;
  private static final float SINK = 0.15f;
  private static final int LOAD_MARGIN = 1;
  private static final int UNLOAD_MARGIN = 2;
  private static final float MAX_INIT_METRES = 600f;

  private final LandscapeShape shape;
  private final AppSettings settings;
  private final Vector3f start;
  private final Node node = new Node("Landscape");
  private final List<Patch> patches = new ArrayList<>();
  private final Map<String, Spatial> models = new HashMap<>();
  private Heightmap heightmap;
  private Material ground;
  private PhysicsRigidBody wall;
  private int patchCells;
  private float patchSize;

  /**
   * Creates the state for a landscape, streamed around the player: the patches under the start are
   * built at once, so a loaded game stands on solid ground wherever it spawns.
   */
  public LandscapeState(final LandscapeShape shape, final AppSettings settings,
      final Vector3f start) {
    super();
    this.shape = shape;
    this.settings = settings;
    this.start = start;
  }

  @Override
  protected void initialize(final Application app) {
    heightmap = Heightmap.generate(shape);
    patchCells = cellsPerPatch(heightmap.getCellSize());
    patchSize = patchCells * heightmap.getCellSize();
    ground = new Material(app.getAssetManager(), GROUND_MATERIAL);
    ground.setBoolean("UseVertexColor", true);
    ground.setBoolean("UseMaterialColors", true);
    ground.setColor("Diffuse", ColorRGBA.White);
    ground.setColor("Ambient", ColorRGBA.White);
    ground.setColor("Specular", ColorRGBA.Black);
    wall = Solids.wall(heightmap);
    final int across = (heightmap.getSamples() - 2) / patchCells + 1;
    for (int row = 0; row < across; row++) {
      for (int column = 0; column < across; column++) {
        final Patch patch = new Patch(column, row);
        node.attachChild(patch.patchNode);
        patches.add(patch);
      }
    }
    models.clear();
    log.info("Landscape {}: {} patches, streamed around the player", shape.seed(), patches.size());
  }

  /** The land's heights. */
  public Heightmap getHeightmap() {
    return heightmap;
  }

  /**
   * How many cells a patch holds, so a patch is about PATCH_METRES metres across whatever the cell
   * size is: a fixed cell count would make the patches as wide as the cells are coarse, and one
   * patch of a coarse land holds a whole region's scenery at once.
   */
  /* default */ static int cellsPerPatch(final float cellSize) {
    return Math.max(1, Math.round(PATCH_METRES / cellSize));
  }

  @Override
  public void update(final float tpf) {
    final Vector3f from = getApplication().getCamera().getLocation();
    final float distance = Setting.DRAW_DISTANCE.meters(settings);
    final float load = distance + LOAD_MARGIN * patchSize;
    final float unload = distance + UNLOAD_MARGIN * patchSize;
    final float loadSq = load * load;
    final float unloadSq = unload * unload;
    final float distanceSq = distance * distance;
    final PhysicsSpace space = physicsSpace().orElseThrow();
    Patch nearest = null;
    float nearestDistSq = Float.MAX_VALUE;
    for (final Patch patch : patches) {
      final float distSq = patch.center.distanceSquared(from);
      if (patch.built && distSq > unloadSq) {
        patch.drop(space);
      } else if (!patch.built && distSq <= loadSq && distSq < nearestDistSq) {
        nearest = patch;
        nearestDistSq = distSq;
      }
      patch.cull(from, distanceSq);
    }
    if (nearest != null) {
      nearest.build(space);
    }
  }

  @Override
  protected void cleanup(final Application app) {
    // Intentionally empty
  }

  @Override
  protected void onEnable() {
    rootNode().attachChild(node);
    final PhysicsSpace space = physicsSpace().orElseThrow();
    space.addCollisionObject(wall);
    final float load = Setting.DRAW_DISTANCE.meters(settings) + LOAD_MARGIN * patchSize;
    final float initialLoad = Math.min(load, MAX_INIT_METRES);
    patches.forEach(patch -> {
      patch.resume(space);
      if (!patch.built && patch.center.distance(start) <= initialLoad) {
        patch.build(space);
      }
    });
  }

  @Override
  protected void onDisable() {
    physicsSpace().ifPresent(space -> {
      space.removeCollisionObject(wall);
      patches.forEach(patch -> patch.suspend(space));
    });
    node.removeFromParent();
  }

  /**
   * One square of the land: its terrain mesh and scenery, with their solid bodies, built when the
   * camera comes within the draw distance plus a margin, dropped when it goes beyond it plus more,
   * and drawn or hidden in between by the draw distance alone.
   */
  /* default */ final class Patch {
    private final int firstColumn;
    private final int firstRow;
    private final float eastFrom;
    private final float southFrom;
    private final float eastTo;
    private final float southTo;
    private final Vector3f center;
    private final Node patchNode = new Node("Patch");
    private final List<PhysicsRigidBody> bodies = new ArrayList<>();
    private boolean built;

    /* default */ Patch(final int column, final int row) {
      firstColumn = column * patchCells;
      firstRow = row * patchCells;
      eastFrom = heightmap.eastOf(firstColumn);
      southFrom = heightmap.southOf(firstRow);
      eastTo = heightmap.eastOf(firstColumn + patchCells);
      southTo = heightmap.southOf(firstRow + patchCells);
      center = new Vector3f(heightmap.eastOf(firstColumn + patchCells / 2), 0,
          heightmap.southOf(firstRow + patchCells / 2));
    }

    /* default */ void build(final PhysicsSpace space) {
      if (built) {
        return;
      }
      built = true;
      final Mesh mesh = TerrainMesh.patch(heightmap, firstColumn, firstRow, patchCells);
      final Geometry terrain = new Geometry("Terrain", mesh);
      terrain.setMaterial(ground);
      patchNode.attachChild(terrain);
      bodies.add(Solids.ground(mesh));
      final Node scenery = new Node("Scenery");
      patchNode.attachChild(scenery);
      final Set<Material> grass = new HashSet<>();
      for (final Scenery kind : Scenery.values()) {
        spread(scenery, kind, grass);
      }
      batch(scenery, grass);
      bodies.forEach(space::addCollisionObject);
    }

    /* default */ void drop(final PhysicsSpace space) {
      if (!built) {
        return;
      }
      built = false;
      bodies.forEach(space::removeCollisionObject);
      bodies.clear();
      patchNode.detachAllChildren();
    }

    /* default */ void suspend(final PhysicsSpace space) {
      if (built) {
        bodies.forEach(space::removeCollisionObject);
      }
    }

    /* default */ void resume(final PhysicsSpace space) {
      if (built) {
        bodies.forEach(space::addCollisionObject);
      }
    }

    /* default */ void cull(final Vector3f from, final float distanceSq) {
      patchNode.setCullHint(built && center.distanceSquared(from) <= distanceSq
          ? CullHint.Inherit : CullHint.Always);
    }

    private void spread(final Node scenery, final Scenery kind, final Set<Material> grass) {
      for (final Prop prop : Scatter.place(heightmap, kind, eastFrom, southFrom, eastTo,
          southTo)) {
        final Spatial spatial = place(prop);
        scenery.attachChild(spatial);
        if (kind == Scenery.GRASS) {
          spatial.depthFirstTraversal(part -> {
            if (part instanceof Geometry geometry) {
              grass.add(geometry.getMaterial());
            }
          });
        }
      }
    }

    private Spatial place(final Prop prop) {
      final Spatial spatial = models.computeIfAbsent(prop.model(),
          path -> getApplication().getAssetManager().loadModel(path)).clone(false);
      final Vector3f base = prop.base().subtractLocal(0, SINK * prop.scale(), 0);
      spatial.setLocalTranslation(base);
      spatial.rotate(0, prop.yaw(), 0);
      spatial.setLocalScale(prop.scale());
      Solids.obstacle(prop, spatial, base).ifPresent(bodies::add);
      return spatial;
    }

    private void batch(final Node scenery, final Set<Material> grass) {
      GeometryBatchFactory.optimize(scenery);
      // Grass casts no shadow: its tufts are too small to see and too many to afford.
      scenery.getChildren().forEach(child -> {
        if (child instanceof Geometry geometry
            && grass.contains(geometry.getMaterial())) {
          geometry.setShadowMode(RenderQueue.ShadowMode.Receive);
        }
      });
    }
  }
}