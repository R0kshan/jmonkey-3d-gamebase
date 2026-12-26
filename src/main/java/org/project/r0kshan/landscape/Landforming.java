package org.project.r0kshan.landscape;

import com.jme3.math.FastMath;

/**
 * Shapes a landscape's land: rolling hills with mountains rising out of them, eased until no
 * slope is steeper than a walkable one, flat in a clearing around the start, and turning into
 * the world's edge near its outline, higher or deeper in some places than others.
 */
final class Landforming {
  private static final long HILL_STREAM = 1;
  private static final long MOUNTAIN_STREAM = 2;
  private static final long PEAK_STREAM = 4;
  private static final int HILL_OCTAVES = 4;
  private static final int MOUNTAIN_OCTAVES = 3;
  private static final int PEAK_OCTAVES = 3;
  private static final float PEAK_SIZE = 40f;
  private static final float PEAK_VARIATION = 0.6f;
  private static final float MOUNTAIN_START = 0.05f;
  private static final float MOUNTAIN_SPREAD = 0.45f;
  private static final float CLEARING_BLEND = 30f;
  private static final float HALF = 0.5f;
  private static final float WALKABLE_SLOPE = 24f;
  private static final float WALKABLE_GRADIENT =
      FastMath.tan(WALKABLE_SLOPE * FastMath.DEG_TO_RAD);
  private static final int EASING_PASSES = 120;

  private final Heightmap map;
  private final LandscapeShape shape;
  private final int samples;
  private final float[] heights;
  private final Noise hills;
  private final Noise mountains;
  private final Noise peaks;

  /* default */ Landforming(final Heightmap map) {
    this.map = map;
    shape = map.getShape();
    samples = map.getSamples();
    heights = new float[samples * samples];
    hills = new Noise(Seeds.derive(shape.seed(), HILL_STREAM));
    mountains = new Noise(Seeds.derive(shape.seed(), MOUNTAIN_STREAM));
    peaks = new Noise(Seeds.derive(shape.seed(), PEAK_STREAM));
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
    final float ridge = mountains.fractal(east / relief.mountainSize(),
        south / relief.mountainSize(), MOUNTAIN_OCTAVES);
    final float peaks = relief.mountainHeight()
        * Heightmap.smoothStep((ridge - MOUNTAIN_START) / MOUNTAIN_SPREAD);
    final float distance = FastMath.sqrt(east * east + south * south);
    final float cleared = (distance - shape.clearingRadius()) / CLEARING_BLEND;
    return (rolling + peaks) * Heightmap.smoothStep(cleared);
  }

  private float atEdge(final float inland, final float east, final float south) {
    final Boundary boundary = shape.boundary();
    final float distance = FastMath.sqrt(east * east + south * south);
    final float edgeStart = map.outlineRadius(FastMath.atan2(south, east)) - boundary.width();
    final float edge = Heightmap.smoothStep((distance - edgeStart) / boundary.width());
    final float peak = 1 + PEAK_VARIATION * peaks.fractal(east / PEAK_SIZE, south / PEAK_SIZE,
        PEAK_OCTAVES);
    return boundary.edge().shape(inland, edge, boundary.height() * peak);
  }

  /** Something done to every sample, given its index and where it is. */
  @FunctionalInterface
  private interface SampleAction {
    void apply(int index, float east, float south);
  }
}
