package org.project.r0kshan.landscape;

import com.jme3.math.FastMath;
import java.util.ArrayList;
import java.util.List;

/**
 * Spreads a kind of scenery over the land, the same way for the same landscape: one chance per
 * square of its spacing, at a random spot in the square, more often inside its clumps, only where
 * the ground suits it, inside the world, and outside the clearing around the start unless the kind
 * fills it.
 */
public final class Scatter {
  private static final float EDGE_MARGIN = 6f;
  private static final float CLEARING_MARGIN = 8f;
  private static final float CLUMP_METRES = 40f;
  private static final int CLUMP_OCTAVES = 2;
  private static final float CLUMP_STRENGTH = 2.5f;
  private static final int DRAWS = 8;
  private static final int JITTER_EAST = 0;
  private static final int JITTER_SOUTH = 1;
  private static final int CHANCE = 2;
  private static final int MODEL = 3;
  private static final int TURN = 4;
  private static final int SIZE = 5;
  private static final long STREAM_BASE = 100;

  private Scatter() {
    // Intentionally empty
  }

  /** Where this kind of scenery stands on this land. */
  public static List<Prop> place(final Heightmap map, final Scenery kind) {
    final float size = map.getShape().size();
    return place(map, kind, -size, -size, size, size);
  }

  /**
   * Where this kind of scenery stands within a box of the land, from east and south bounds to
   * east and south bounds, the box's east and south edges included and its far edges excluded.
   * The same props as {@link #place(Heightmap, Scenery)}, sliced by box, so patches built one by
   * one hold exactly the scenery of the whole land between them.
   */
  public static List<Prop> place(final Heightmap map, final Scenery kind, final float eastFrom,
      final float southFrom, final float eastTo, final float southTo) {
    final LandscapeShape shape = map.getShape();
    final long stream = Seeds.derive(shape.seed(), STREAM_BASE + kind.ordinal());
    final Noise clumps = new Noise(stream);
    final Spread spread = kind.getSpread();
    final int squares = (int) Math.ceil(shape.size() / spread.spacing());
    final float start = -squares * spread.spacing() / 2;
    final int firstColumn = range((eastFrom - start) / spread.spacing(), squares) - 1;
    final int lastColumn = range((eastTo - start) / spread.spacing(), squares) + 1;
    final int firstRow = range((southFrom - start) / spread.spacing(), squares) - 1;
    final int lastRow = range((southTo - start) / spread.spacing(), squares) + 1;
    final List<Prop> props = new ArrayList<>();
    for (int row = Math.max(firstRow, 0); row <= Math.min(lastRow, squares - 1); row++) {
      for (int column = Math.max(firstColumn, 0); column <= Math.min(lastColumn, squares - 1);
          column++) {
        final Draws draws = new Draws(stream, column, row);
        final float east = start + (column + draws.get(JITTER_EAST)) * spread.spacing();
        final float south = start + (row + draws.get(JITTER_SOUTH)) * spread.spacing();
        final float clumping = 1 + spread.clumping() * CLUMP_STRENGTH
            * clumps.fractal(east / CLUMP_METRES, south / CLUMP_METRES, CLUMP_OCTAVES);
        final boolean inside = east >= eastFrom && east < eastTo && south >= southFrom
            && south < southTo;
        if (draws.get(CHANCE) < spread.chance() * clumping && fits(map, kind, east, south)
            && inside) {
          props.add(prop(map, kind, draws, east, south));
        }
      }
    }
    return props;
  }

  /** The square of the spacing grid a bound falls in, clamped to the land's squares. */
  private static int range(final float offset, final int squares) {
    return Math.clamp((int) Math.floor(offset), 0, squares - 1);
  }

  private static boolean fits(final Heightmap map, final Scenery kind, final float east,
      final float south) {
    final float clearing = kind.fillsClearing() ? 0f
        : map.getShape().clearingRadius() + CLEARING_MARGIN;
    return east * east + south * south > clearing * clearing
        && map.isInside(east, south, EDGE_MARGIN)
        && kind.canStandOn(map.heightAt(east, south), map.slopeAt(east, south));
  }

  private static Prop prop(final Heightmap map, final Scenery kind, final Draws draws,
      final float east, final float south) {
    return new Prop(kind, kind.model(draws.get(MODEL)), east, map.heightAt(east, south), south,
        draws.get(TURN) * FastMath.TWO_PI, kind.scale(draws.get(SIZE)));
  }

  /** The random numbers drawn for one square. */
  private record Draws(long stream, int column, int row) {
    /* default */ float get(final int draw) {
      return (float) Seeds.unit(stream, column, (long) row * DRAWS + draw);
    }
  }
}
