package org.project.r0kshan.landscape;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Scenery stands where it should, the same way every time, and plenty of it. */
public class ScatterTest {
  private static final int PATCH_CELLS = 32;
  private static final long CRASHED_WORLD = 3_402_439_068_638_798_042L;

  private final Heightmap map =
      Heightmap.generate(LandscapeShape.defaults(11L).withSize(400f, 2f));

  @Test
  void testDrawsClosestToOneStillPickAModel() {
    final Heightmap world = Heightmap.generate(LandscapeShape.defaults(CRASHED_WORLD));
    assertFalse(Scatter.place(world, Scenery.PLANTS).isEmpty());
  }

  @Test
  void testTheSameLandGetsTheSameScenery() {
    assertEquals(Scatter.place(map, Scenery.BOULDERS), Scatter.place(map, Scenery.BOULDERS));
  }

  @Test
  void testEveryKindOfSceneryAppears() {
    for (final Scenery kind : Scenery.values()) {
      assertFalse(Scatter.place(map, kind).isEmpty(), kind.name());
    }
  }

  @Test
  void testSceneryStandsOnGroundThatSuitsIt() {
    final float clearing = map.getShape().clearingRadius();
    for (final Scenery kind : Scenery.values()) {
      for (final Prop prop : Scatter.place(map, kind)) {
        assertTrue(map.isInside(prop.east(), prop.south(), 0f));
        if (!kind.fillsClearing()) {
          assertTrue(prop.base().length() > clearing);
        }
        assertEquals(map.heightAt(prop.east(), prop.south()), prop.height());
        assertTrue(kind.canStandOn(prop.height(), map.slopeAt(prop.east(), prop.south())));
        assertNotNull(ScatterTest.class.getResource("/assets/" + prop.model()), prop.model());
      }
    }
  }

  @Test
  void testGrassCoversTheWholeLand() {
    final List<Prop> grass = Scatter.place(map, Scenery.GRASS);
    final float clearing = map.getShape().clearingRadius();
    assertTrue(grass.size() > 1000, grass.size() + " tufts");
    assertTrue(grass.stream().anyMatch(prop -> prop.base().length() < clearing),
        "none in the clearing");
  }

  @Test
  void testTreesMakeWoods() {
    final List<Prop> trees = Scatter.place(map, Scenery.BROADLEAF_TREES);
    assertTrue(trees.size() > 40, trees.size() + " trees");
  }

  @Test
  void testBoxesHoldExactlyThePropsOfTheWholeLand() {
    final int across = (map.getSamples() - 2) / PATCH_CELLS + 1;
    for (final Scenery kind : Scenery.values()) {
      final List<Prop> whole = Scatter.place(map, kind);
      final Set<Prop> boxed = new HashSet<>();
      int counted = 0;
      for (int row = 0; row < across; row++) {
        for (int column = 0; column < across; column++) {
          final List<Prop> box = Scatter.place(map, kind, map.eastOf(column * PATCH_CELLS),
              map.southOf(row * PATCH_CELLS), map.eastOf((column + 1) * PATCH_CELLS),
              map.southOf((row + 1) * PATCH_CELLS));
          counted += box.size();
          boxed.addAll(box);
        }
      }
      assertEquals(whole.size(), counted, kind.name() + " counted twice or lost");
      assertEquals(new HashSet<>(whole), boxed, kind.name() + " boxed differently");
    }
  }
}
