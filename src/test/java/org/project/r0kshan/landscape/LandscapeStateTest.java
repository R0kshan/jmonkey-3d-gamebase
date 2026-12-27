package org.project.r0kshan.landscape;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.jme3.bullet.BulletAppState;
import com.jme3.bullet.PhysicsSpace;
import com.jme3.bullet.collision.PhysicsRayTestResult;
import com.jme3.material.Material;
import com.jme3.math.Vector3f;
import com.jme3.renderer.queue.RenderQueue;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial.CullHint;
import com.jme3.system.AppSettings;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.project.r0kshan.Headless;
import org.project.r0kshan.settings.Setting;

/** In a running game the land is solid underfoot, walled in at its outline, and covered. */
public class LandscapeStateTest {
  private static final float ABOVE = 300f;

  private Headless<Headless.EmptyApp> game;
  private final AppSettings settings = Setting.defaults();
  private LandscapeState landscape;

  @BeforeEach
  protected void setUp() {
    game = Headless.launch();
    landscape = new LandscapeState(LandscapeShape.defaults(21L).withSize(400f, 2f), settings,
        Vector3f.ZERO);
    game.run(() -> game.app().getStateManager().attach(new BulletAppState()));
    game.frames(1);
    game.run(() -> game.app().getStateManager().attach(landscape));
    game.frames(2);
  }

  @AfterEach
  protected void tearDown() {
    game.close();
  }

  private PhysicsSpace space() {
    return game.app().getStateManager().getState(BulletAppState.class).getPhysicsSpace();
  }

  private float groundBelow(final float east, final float south) {
    return game.call(() -> {
      final Vector3f from = new Vector3f(east, ABOVE, south);
      final List<PhysicsRayTestResult> hits =
          space().rayTest(from, new Vector3f(east, -ABOVE, south));
      final float nearest = hits.stream().map(PhysicsRayTestResult::getHitFraction)
          .min(Float::compare).orElseThrow();
      return from.y - nearest * 2 * ABOVE;
    });
  }

  @Test
  public void testTheGroundIsSolidWhereTheLandIs() {
    final Heightmap map = landscape.getHeightmap();
    assertEquals(0f, groundBelow(3f, -4f), 0.01f);
    final float east = 70.3f;
    final float south = -55.1f;
    assertTrue(groundBelow(east, south) >= map.heightAt(east, south) - 0.01f);
  }

  @Test
  public void testAWallStandsAtTheOutline() {
    final float radius = landscape.getHeightmap().outlineRadius(0f);
    final int hits = game.call(() -> space().rayTest(new Vector3f(radius - 3f, ABOVE / 2, 0.1f),
        new Vector3f(radius + 3f, ABOVE / 2, 0.1f)).size());
    assertTrue(hits > 0);
  }

  @Test
  public void testSceneryCoversTheLand() {
    final int geometries = game.call(() -> {
      final Node root = game.app().getRootNode();
      final int[] count = {0};
      root.depthFirstTraversal(spatial -> {
        if (spatial instanceof Geometry geometry && !"Terrain".equals(geometry.getName())) {
          count[0]++;
        }
      });
      return count[0];
    });
    assertTrue(geometries > 20, geometries + " scenery geometries");
  }

  @Test
  public void testTheLandStreamsAroundTheCamera() {
    assertEquals(patchCount(), builtPatches());
    Setting.DRAW_DISTANCE.select(settings, 0);
    game.frames(1);
    final long hidden = hiddenPatches();
    assertTrue(hidden > 0 && hidden < patchCount(),
        hidden + " of " + patchCount() + " hidden at 150 m");
    game.run(() -> game.app().getCamera().setLocation(new Vector3f(900f, 0f, 0f)));
    game.frames(1);
    assertEquals(0, builtPatches());
    assertFalse(solidAt(50f, 50f), "the land far away is dropped, not solid");
    game.run(() -> game.app().getCamera().setLocation(new Vector3f(0f, 0f, 0f)));
    Setting.DRAW_DISTANCE.select(settings, 1);
    game.frames(1);
    final long built = builtPatches();
    assertTrue(built > 0 && built < patchCount(),
        built + " of " + patchCount() + " built after one frame");
    game.frames((int) patchCount());
    assertEquals(patchCount(), builtPatches());
  }

  @Test
  public void testAPatchStaysAboutTheSameWidthWhateverTheCells() {
    for (final float cell : new float[] {0.5f, 2f, 50f}) {
      final float width = LandscapeState.cellsPerPatch(cell) * cell;
      assertTrue(width > 32f && width < 128f, cell + " m cells give a " + width + " m patch");
    }
  }

  @Test
  public void testGrassCastsNoShadowWhileTheRestCasts() {
    final Set<Material> grass = grassMaterials();
    final int[] checked = {0};
    final int[] wrong = {0};
    game.run(() -> landscapeNode().depthFirstTraversal(part -> {
      if (part instanceof Geometry geometry) {
        checked[0]++;
        final boolean quiet = geometry.getLocalShadowMode() == RenderQueue.ShadowMode.Receive;
        final boolean tuft = grass.stream()
            .anyMatch(material -> material.contentEquals(geometry.getMaterial()));
        if (quiet != tuft) {
          wrong[0]++;
        }
      }
    }));
    assertEquals(0, wrong[0], wrong[0] + " of " + checked[0] + " geometries shadowed wrongly");
    assertTrue(checked[0] > 20, checked[0] + " geometries");
  }

  private Set<Material> grassMaterials() {
    return game.call(() -> {
      final Set<Material> materials = new HashSet<>();
      for (final String model : Scenery.GRASS.getModels()) {
        game.app().getAssetManager().loadModel(model).depthFirstTraversal(part -> {
          if (part instanceof Geometry geometry) {
            materials.add(geometry.getMaterial());
          }
        });
      }
      return materials;
    });
  }

  private long patchCount() {
    return game.call(() -> landscapeNode().getChildren().size());
  }

  private long builtPatches() {
    return game.call(() -> landscapeNode().getChildren().stream()
        .filter(patch -> patch instanceof Node patchNode && !patchNode.getChildren().isEmpty())
        .count());
  }

  private long hiddenPatches() {
    return game.call(() -> landscapeNode().getChildren().stream()
        .filter(patch -> patch.getCullHint() == CullHint.Always)
        .count());
  }

  private boolean solidAt(final float east, final float south) {
    return game.call(() -> !space().rayTest(new Vector3f(east, ABOVE, south),
        new Vector3f(east, -ABOVE, south)).isEmpty());
  }

  private Node landscapeNode() {
    return (Node) game.app().getRootNode().getChild("Landscape");
  }
}
