package org.project.r0kshan.landscape;

import com.jme3.math.FastMath;
import java.util.ArrayList;
import java.util.List;

/**
 * Shapes a landscape's land: rolling hills with mountains rising out of them at random places,
 * eased until no slope is steeper than a walkable one, flat in a clearing around the start, and
 * turning into the world's edge near its outline.
 */
final class Landforming {
  private static final long HILL_STREAM = 1;
  private static final long MOUNTAIN_STREAM = 2;
  private static final long EDGE_STREAM = 4;
  private static final int HILL_OCTAVES = 4;
  private static final int MOUNTAIN_COUNT = 8;
  private static final int MOUNTAIN_ANGLE = 0;
  private static final int MOUNTAIN_REACH = 1;
  private static final int MOUNTAIN_WIDTH = 2;
  private static final int MOUNTAIN_HEIGHT = 3;
  private static final float NEAREST_MOUNTAIN = 0.35f;
  private static final float FARTHEST_MOUNTAIN = 0.6f;
  private static final float WIDTH_VARIATION = 0.25f;
  private static final float HEIGHT_VARIATION = 0.3f;
  private static final int EDGE_OCTAVES = 3;
  private static final float EDGE_SIZE = 40f;
  private static final float EDGE_VARIATION = 0.6f;
  private static final float CLEARING_BLEND = 30f;
  private static final float HALF = 0.5f;
  private static final float WALKABLE_SLOPE = 24f;
  private static final float WALKABLE_GRADIENT =
      FastMath.tan(WALKABLE_SLOPE * FastMath.DEG_TO_RAD);
  private static final int EASING_PASSES = 240;

  private final Heightmap map;
  private final LandscapeShape shape;
  private final int samples;
  private final float[] heights;
  private final Noise hills;
  private final Noise edgeRise;
  private final List<Mountain> mountains = new ArrayList<>();

  /* default */ Landforming(final Heightmap map) {
    this.map = map;
    shape = map.getShape();
    samples = map.getSamples();
    heights = new float[samples * samples];
    hills = new Noise(Seeds.derive(shape.seed(), HILL_STREAM));
    edgeRise = new Noise(Seeds.derive(shape.seed(), EDGE_STREAM));
    final long stream = Seeds.derive(shape.seed(), MOUNTAIN_STREAM);
    for (int index = 0; index < MOUNTAIN_COUNT; index++) {
      mountains.add(mountain(stream, index));
    }
  }

  /** The heights of every sample, row by row from the north west corner. */
  /* default */ float[] form() {
    forEachSample((index, east, south) -> heights[index] = inland(east, south));
    easeSlopes();
    forEachSample((index, east, south) -> heights[index] =
        atEdge(clearedAround(heights[index], east, south), east, south));
    return heights.clone();
  }

  private void forEachSample(final SampleAction action) {
    for (int row = 0; row < samples; row++) {
      for (int column = 0; column < samples; column++) {
        action.apply(row * samples + column, map.eastOf(column), map.southOf(row));
      }
    }
  }

  private void easeSlopes() {
    final float steepest = WALKABLE_GRADIENT * shape.cellSize();
    for (int pass = 0; pass < EASING_PASSES; pass++) {
      for (int row = 0; row < samples; row++) {
        for (int column = 0; column < samples; column++) {
          easeTowards(column, row, column + 1, row, steepest);
          easeTowards(column, row, column, row + 1, steepest);
        }
      }
    }
  }

  private void easeTowards(final int column, final int row, final int nextColumn,
      final int nextRow, final float steepest) {
    if (nextColumn >= samples || nextRow >= samples) {
      return;
    }
    final int here = row * samples + column;
    final int next = nextRow * samples + nextColumn;
    final float excess = Math.abs(heights[here] - heights[next]) - steepest;
    if (excess > 0) {
      final float shift = Math.copySign(excess * HALF, heights[here] - heights[next]);
      heights[here] -= shift;
      heights[next] += shift;
    }
  }

  private float clearedAround(final float height, final float east, final float south) {
    final float beyond = FastMath.sqrt(east * east + south * south) - shape.clearingRadius();
    return Math.min(height, Math.max(0f, beyond) * WALKABLE_GRADIENT);
  }

  private float inland(final float east, final float south) {
    final Relief relief = shape.relief();
    final float rolling = relief.hillHeight() * (HALF + HALF * hills.fractal(
        east / relief.hillSize(), south / relief.hillSize(), HILL_OCTAVES));
    final float distance = FastMath.sqrt(east * east + south * south);
    final float cleared = (distance - shape.clearingRadius()) / CLEARING_BLEND;
    return (rolling + mountainAt(east, south)) * Heightmap.smoothStep(cleared);
  }

  /** The highest mountain over a point, and so the height of the land there. */
  private float mountainAt(final float east, final float south) {
    float rise = 0;
    for (final Mountain mountain : mountains) {
      final float across = east - mountain.east();
      final float down = south - mountain.south();
      final float away = FastMath.sqrt(across * across + down * down) / mountain.width();
      rise = Math.max(rise, mountain.height() * Heightmap.smoothStep(1 - away));
    }
    return rise;
  }

  /** One mountain, at a random place inside the world's outline, of a random size. */
  private Mountain mountain(final long stream, final int index) {
    final Relief relief = shape.relief();
    final float angle = (float) Seeds.unit(stream, index, MOUNTAIN_ANGLE) * FastMath.TWO_PI;
    final float reach = map.outlineRadius(angle);
    final float out = NEAREST_MOUNTAIN + (FARTHEST_MOUNTAIN - NEAREST_MOUNTAIN)
        * (float) Seeds.unit(stream, index, MOUNTAIN_REACH);
    final float wide = 1 + WIDTH_VARIATION * (2f * (float) Seeds.unit(stream, index,
        MOUNTAIN_WIDTH) - 1);
    final float tall = 1 + HEIGHT_VARIATION * (2f * (float) Seeds.unit(stream, index,
        MOUNTAIN_HEIGHT) - 1);
    return new Mountain(reach * out * FastMath.cos(angle), reach * out * FastMath.sin(angle),
        relief.mountainSize() * wide, relief.mountainHeight() * tall);
  }

  private float atEdge(final float inland, final float east, final float south) {
    final Boundary boundary = shape.boundary();
    final float distance = FastMath.sqrt(east * east + south * south);
    final float edgeStart = map.outlineRadius(FastMath.atan2(south, east)) - boundary.width();
    final float edge = Heightmap.smoothStep((distance - edgeStart) / boundary.width());
    final float varying = 1 + EDGE_VARIATION
        * edgeRise.fractal(east / EDGE_SIZE, south / EDGE_SIZE, EDGE_OCTAVES);
    return boundary.edge().shape(inland, edge, boundary.height() * varying);
  }

  /** Something done to every sample, given its index and where it is. */
  @FunctionalInterface
  private interface SampleAction {
    void apply(int index, float east, float south);
  }

  /** One mountain: where its top is, how far its foot reaches and how high it is. */
  private record Mountain(float east, float south, float width, float height) {
  }
}