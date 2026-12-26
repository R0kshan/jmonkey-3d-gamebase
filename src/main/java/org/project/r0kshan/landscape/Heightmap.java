package org.project.r0kshan.landscape;

import com.jme3.math.FastMath;

/**
 * The height of the land on a square grid of samples, centred on the start, as
 * {@link Landforming} shapes it, and the world's wandering outline. Between samples the land is
 * two flat triangles per cell, split along the diagonal from the top left corner to the bottom
 * right one, as {@link TerrainMesh} draws it.
 */
public final class Heightmap {
  private static final long OUTLINE_STREAM = 3;
  private static final int OUTLINE_OCTAVES = 3;
  private static final float OUTLINE_WIGGLES = 1.6f;
  private static final float EDGE_MARGIN_CELLS = 2f;
  private static final float HALF = 0.5f;

  private final LandscapeShape shape;
  private final int samples;
  private final float origin;
  private float[] heights;
  private final Noise outline;

  private Heightmap(final LandscapeShape shape) {
    this.shape = shape;
    samples = Math.round(shape.size() / shape.cellSize()) + 1;
    origin = -(samples - 1) * shape.cellSize() * HALF;
    outline = new Noise(Seeds.derive(shape.seed(), OUTLINE_STREAM));
  }

  /** The land of a landscape. */
  public static Heightmap generate(final LandscapeShape shape) {
    final Heightmap map = new Heightmap(shape);
    map.heights = new Landforming(map).form();
    return map;
  }

  /** The landscape this land was made from. */
  public LandscapeShape getShape() {
    return shape;
  }

  /** How many samples each side of the grid has. */
  public int getSamples() {
    return samples;
  }

  /** The distance between neighbouring samples. */
  public float getCellSize() {
    return shape.cellSize();
  }

  /** How far east a column of samples is. */
  public float eastOf(final int column) {
    return origin + column * shape.cellSize();
  }

  /** How far south a row of samples is. */
  public float southOf(final int row) {
    return origin + row * shape.cellSize();
  }

  /** The height of one sample. */
  public float sample(final int column, final int row) {
    final int clampedColumn = Math.clamp(column, 0, samples - 1);
    final int clampedRow = Math.clamp(row, 0, samples - 1);
    return heights[clampedRow * samples + clampedColumn];
  }

  /** The height of the land at a point. */
  public float heightAt(final float east, final float south) {
    return cellAt(east, south).height();
  }

  /** How steep the land is at a point, in degrees. */
  public float slopeAt(final float east, final float south) {
    return cellAt(east, south).slope(shape.cellSize());
  }

  /** How far the world reaches from the start in a direction, given as an angle in radians. */
  public float outlineRadius(final float angle) {
    final float reach = (samples - 1) * shape.cellSize() * HALF
        - EDGE_MARGIN_CELLS * shape.cellSize();
    final float wander = HALF + HALF * outline.fractal(FastMath.cos(angle) * OUTLINE_WIGGLES,
        FastMath.sin(angle) * OUTLINE_WIGGLES, OUTLINE_OCTAVES);
    return reach * (1 - shape.boundary().variation() * wander);
  }

  /** Whether a point is inside the world, at least some distance in from its outline. */
  public boolean isInside(final float east, final float south, final float margin) {
    return FastMath.sqrt(east * east + south * south)
        <= outlineRadius(FastMath.atan2(south, east)) - margin;
  }

  private Cell cellAt(final float east, final float south) {
    final float column = (east - origin) / shape.cellSize();
    final float row = (south - origin) / shape.cellSize();
    final int left = Math.clamp((int) Math.floor(column), 0, samples - 2);
    final int top = Math.clamp((int) Math.floor(row), 0, samples - 2);
    return new Cell(sample(left, top), sample(left + 1, top), sample(left, top + 1),
        sample(left + 1, top + 1), Math.clamp(column - left, 0f, 1f),
        Math.clamp(row - top, 0f, 1f));
  }

  /* default */ static float smoothStep(final float value) {
    final float clamped = FastMath.clamp(value, 0f, 1f);
    return clamped * clamped * (3 - 2 * clamped);
  }

  /**
   * One cell of the grid, its corner heights and where a point lies in it, split into the
   * triangle above its diagonal (towards the east) and the one below it (towards the south).
   */
  private record Cell(float topLeft, float topRight, float bottomLeft, float bottomRight,
      float across, float down) {
    /* default */ float height() {
      return topLeft + across * eastward() + down * southward();
    }

    /* default */ float slope(final float cellSize) {
      final float rise = FastMath.sqrt(eastward() * eastward() + southward() * southward());
      return FastMath.atan(rise / cellSize) * FastMath.RAD_TO_DEG;
    }

    private boolean isEastTriangle() {
      return across >= down;
    }

    private float eastward() {
      return isEastTriangle() ? topRight - topLeft : bottomRight - bottomLeft;
    }

    private float southward() {
      return isEastTriangle() ? bottomRight - topRight : bottomLeft - topLeft;
    }
  }
}
