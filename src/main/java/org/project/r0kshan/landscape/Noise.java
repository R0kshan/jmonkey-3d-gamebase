package org.project.r0kshan.landscape;

/**
 * Smooth random variation over a plane, the same for the same seed: Perlin's gradient noise,
 * alone or summed over finer and finer octaves.
 */
public final class Noise {
  private static final int SIZE = 256;
  private static final int MASK = SIZE - 1;
  private static final int GRADIENTS = 8;
  private static final float OCTAVE_FREQUENCY = 2f;
  private static final float OCTAVE_WEIGHT = 0.5f;
  private static final float[][] DIRECTIONS = {
      {1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {-1, 1}, {1, -1}, {-1, -1}};

  private final int[] permutation = new int[SIZE * 2];

  /** Noise for this seed. */
  public Noise(final long seed) {
    final int[] order = new int[SIZE];
    for (int index = 0; index < SIZE; index++) {
      order[index] = index;
    }
    for (int index = SIZE - 1; index > 0; index--) {
      final int other = (int) (Seeds.unit(seed, index, 0) * (index + 1));
      final int kept = order[index];
      order[index] = order[other];
      order[other] = kept;
    }
    for (int index = 0; index < permutation.length; index++) {
      permutation[index] = order[index & MASK];
    }
  }

  /** The noise at a point, between -1 and 1, changing over about one unit. */
  public float value(final float east, final float north) {
    final int column = (int) Math.floor(east);
    final int row = (int) Math.floor(north);
    final float across = east - column;
    final float upward = north - row;
    final float bottom = lerp(fade(across), corner(column, row, across, upward),
        corner(column + 1, row, across - 1, upward));
    final float top = lerp(fade(across), corner(column, row + 1, across, upward - 1),
        corner(column + 1, row + 1, across - 1, upward - 1));
    return lerp(fade(upward), bottom, top);
  }

  /** The noise summed over octaves, each twice as fine and half as strong, between -1 and 1. */
  public float fractal(final float east, final float north, final int octaves) {
    float sum = 0;
    float weight = 1;
    float total = 0;
    float frequency = 1;
    for (int octave = 0; octave < octaves; octave++) {
      sum += weight * value(east * frequency, north * frequency);
      total += weight;
      weight *= OCTAVE_WEIGHT;
      frequency *= OCTAVE_FREQUENCY;
    }
    return sum / total;
  }

  private float corner(final int column, final int row, final float across, final float upward) {
    final float[] direction =
        DIRECTIONS[permutation[permutation[column & MASK] + (row & MASK)] % GRADIENTS];
    return direction[0] * across + direction[1] * upward;
  }

  private static float fade(final float value) {
    return value * value * value * (value * (value * 6 - 15) + 10);
  }

  private static float lerp(final float amount, final float start, final float target) {
    return start + amount * (target - start);
  }
}
