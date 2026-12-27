package org.project.r0kshan.landscape;

import lombok.extern.log4j.Log4j2;
import org.project.r0kshan.GameConfig;

/**
 * Everything that decides a landscape: its seed, how wide the square it fits in is, how far apart
 * its height samples are, the radius of the flat clearing around the start, its relief and its
 * edge. Distances in metres. The width and the number of cells come from {@code game.properties},
 * so the cell size is their quotient: raising the cells makes the land finer over the same width,
 * at the square of the cost.
 */
@Log4j2
public record LandscapeShape(long seed, float size, float cellSize, float clearingRadius,
    Relief relief, Boundary boundary) {
  private static final int DEFAULT_CELLS = GameConfig.number("landscape.cells", 200);
  private static final int DEFAULT_SIZE = GameConfig.number("landscape.size", 400);
  private static final float DEFAULT_CELL = DEFAULT_SIZE / (float) DEFAULT_CELLS;
  private static final int FINEST_CELLS = 2000;
  private static final float DEFAULT_CLEARING = 40f;
  private static final Relief DEFAULT_RELIEF = new Relief(10f, 90f, 40f, 78f);
  private static final Boundary DEFAULT_BOUNDARY =
      new Boundary(WorldEdge.PLAINS, 45f, 0f, 0.3f);
  private static final int FEWEST_CELLS = 2;

  /** Checks that the landscape makes sense. */
  public LandscapeShape {
    if (cellSize <= 0 || size < cellSize * FEWEST_CELLS || clearingRadius < 0 || relief == null
        || boundary == null) {
      throw new IllegalArgumentException("needs a size of a few cells, a clearing radius not"
          + " below 0, a relief and a boundary");
    }
  }

  /** The game's landscape for a seed. */
  public static LandscapeShape defaults(final long seed) {
    if (DEFAULT_CELLS > FINEST_CELLS) {
      log.warn("landscape.cells is {}, so the land has about {} million height samples however "
          + "wide it is, and generating them takes minutes. Lower it, or raise landscape.size "
          + "with it to keep the same detail over a wider world.", DEFAULT_CELLS,
          (long) DEFAULT_CELLS * DEFAULT_CELLS / 1_000_000);
    }
    return new LandscapeShape(seed, DEFAULT_SIZE, DEFAULT_CELL, DEFAULT_CLEARING,
        DEFAULT_RELIEF, DEFAULT_BOUNDARY);
  }

  /** The same landscape with another edge. */
  public LandscapeShape withBoundary(final Boundary other) {
    return new LandscapeShape(seed, size, cellSize, clearingRadius, relief, other);
  }

  /** The same landscape, as wide as given and cut into cells that far apart. */
  public LandscapeShape withSize(final float width, final float cellSize) {
    return new LandscapeShape(seed, width, cellSize, clearingRadius, relief, boundary);
  }
}
