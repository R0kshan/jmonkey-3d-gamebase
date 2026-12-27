package org.project.r0kshan.landscape;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.jme3.math.FastMath;
import org.junit.jupiter.api.Test;

/** The land: the same for the same seed, flat at the start, walkable inside, shaped at the edge. */
public class HeightmapTest {
  private static final long SEED = 42L;
  private static final float WALKABLE = 35f;
  private static final float TOLERANCE = 1e-4f;
  private static final float RIM = 0.1f;
  private static final float DROP_HEIGHT = 55f;
  private static final int DIRECTIONS = 64;

  private static final LandscapeShape LAND = LandscapeShape.defaults(SEED).withSize(400f, 2f);

  private final Heightmap map = Heightmap.generate(LAND);

  private static Heightmap withEdge(final WorldEdge edge, final float height) {
    final LandscapeShape shape = LAND;
    final Boundary boundary = shape.boundary();
    return Heightmap.generate(shape.withBoundary(
        new Boundary(edge, boundary.width(), height, boundary.variation())));
  }

  @Test
  public void testTheSameSeedMakesTheSameLand() {
    final Heightmap again = Heightmap.generate(LAND);
    for (int index = 0; index < map.getSamples(); index++) {
      assertEquals(map.sample(index, index), again.sample(index, index));
    }
  }

  @Test
  public void testAnotherSeedMakesOtherLand() {
    final Heightmap other =
        Heightmap.generate(LandscapeShape.defaults(SEED + 1).withSize(400f, 2f));
    assertNotEquals(map.heightAt(80f, 60f), other.heightAt(80f, 60f));
  }

  @Test
  public void testTheClearingAroundTheStartIsFlat() {
    final float radius = map.getShape().clearingRadius() - map.getCellSize() * 1.5f;
    for (float east = -radius; east <= radius; east += 1.7f) {
      for (float south = -radius; south <= radius; south += 1.7f) {
        if (east * east + south * south < radius * radius) {
          assertEquals(0f, map.heightAt(east, south), TOLERANCE);
        }
      }
    }
  }

  @Test
  public void testTheLandHasRelief() {
    float highest = 0;
    for (float east = -100f; east <= 100f; east += 5f) {
      highest = Math.max(highest, map.heightAt(east, 90f));
    }
    assertTrue(highest > 3f, "highest " + highest);
  }

  @Test
  public void testTheLandInsideIsWalkable() {
    final float margin = map.getShape().boundary().width();
    for (float east = -200f; east <= 200f; east += 1.3f) {
      for (float south = -200f; south <= 200f; south += 1.3f) {
        if (map.isInside(east, south, margin)) {
          assertTrue(map.slopeAt(east, south) <= WALKABLE, "slope at " + east + "," + south);
        }
      }
    }
  }

  @Test
  public void testTheLandHasNoCliffsBetweenTheSamples() {
    final float margin = map.getShape().boundary().width();
    final float step = 0.9f;
    final float limit = FastMath.tan(38f * FastMath.DEG_TO_RAD) * step;
    for (float east = -150f; east <= 150f; east += 3.7f) {
      for (float south = -150f; south <= 150f; south += 3.7f) {
        if (map.isInside(east, south, margin)) {
          final float height = map.heightAt(east, south);
          assertTrue(Math.abs(map.heightAt(east + step, south) - height) < limit,
              "cliff at " + east + "," + south);
          assertTrue(Math.abs(map.heightAt(east, south + step) - height) < limit,
              "cliff at " + east + "," + south);
        }
      }
    }
  }

  @Test
  public void testHeightsBetweenSamplesLieOnTheTriangles() {
    final float east = map.eastOf(120);
    final float south = map.southOf(70);
    final float cell = map.getCellSize();
    assertEquals(map.sample(120, 70), map.heightAt(east, south), TOLERANCE);
    final float halfway = (map.sample(120, 70) + map.sample(121, 71)) / 2;
    assertEquals(halfway, map.heightAt(east + cell / 2, south + cell / 2), TOLERANCE);
  }

  @Test
  public void testTheOutlineWandersInAndOut() {
    float nearest = Float.MAX_VALUE;
    float farthest = 0;
    for (int direction = 0; direction < DIRECTIONS; direction++) {
      final float radius = map.outlineRadius(direction * FastMath.TWO_PI / DIRECTIONS);
      nearest = Math.min(nearest, radius);
      farthest = Math.max(farthest, radius);
    }
    assertTrue(farthest - nearest > 10f, nearest + " to " + farthest);
    assertTrue(farthest < map.getShape().size() / 2);
  }

  @Test
  public void testBeyondTheOutlineIsOutside() {
    final float radius = map.outlineRadius(0f);
    assertTrue(map.isInside(radius - 1f, 0f, 0f));
    assertFalse(map.isInside(radius + 1f, 0f, 0f));
  }

  @Test
  public void testMountainsRiseAwayFromTheEdge() {
    final float margin = map.getShape().boundary().width();
    float highest = 0;
    for (float east = -200f; east <= 200f; east += 4f) {
      for (float south = -200f; south <= 200f; south += 4f) {
        if (map.isInside(east, south, margin)) {
          highest = Math.max(highest, map.heightAt(east, south));
        }
      }
    }
    assertTrue(highest > map.getShape().relief().mountainHeight() / 2, "highest " + highest);
  }

  @Test
  public void testTheEdgeIsFlat() {
    for (int direction = 0; direction < DIRECTIONS; direction++) {
      final float angle = direction * FastMath.TWO_PI / DIRECTIONS;
      final float radius = map.outlineRadius(angle);
      final float east = radius * FastMath.cos(angle);
      final float south = radius * FastMath.sin(angle);
      assertEquals(0f, map.heightAt(east, south), RIM);
    }
  }

  @Test
  public void testTheLandDropsAwayAtTheEdge() {
    final Heightmap drop = withEdge(WorldEdge.DROP, DROP_HEIGHT);
    assertTrue(drop.heightAt(drop.outlineRadius(0f) + 1f, 0f) < -DROP_HEIGHT / 2);
  }
}
