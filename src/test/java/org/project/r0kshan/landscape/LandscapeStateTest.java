package org.project.r0kshan.landscape;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.jme3.bullet.BulletAppState;
import com.jme3.bullet.PhysicsSpace;
import com.jme3.bullet.collision.PhysicsRayTestResult;
import com.jme3.math.Vector3f;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial.CullHint;
import com.jme3.system.AppSettings;
import java.util.List;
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
    landscape = new LandscapeState(LandscapeShape.defaults(21L), settings);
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
  public void testPatchesBeyondTheDrawDistanceAreHidden() {
    Setting.DRAW_DISTANCE.select(settings, 0);
    game.frames(1);
    final long hiddenNear = hiddenPatches();
    assertTrue(hiddenNear > 0 && hiddenNear < patchCount(),
        hiddenNear + " of " + patchCount() + " hidden at 150 m");
    game.run(() -> game.app().getCamera().setLocation(new Vector3f(10_000f, 0, 0)));
    game.frames(1);
    assertEquals(patchCount(), hiddenPatches());
  }

  private long patchCount() {
    return game.call(() -> landscapeNode().getChildren().size());
  }

  private long hiddenPatches() {
    return game.call(() -> landscapeNode().getChildren().stream()
        .filter(patch -> patch.getCullHint() == CullHint.Always)
        .count());
  }

  private Node landscapeNode() {
    return (Node) game.app().getRootNode().getChild("Landscape");
  }
}
