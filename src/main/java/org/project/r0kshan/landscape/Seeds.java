package org.project.r0kshan.landscape;

/**
 * Random numbers that depend only on a seed and a place, so the same world comes out of the same
 * seed: SplitMix64 applied to the seed and the place's indices.
 */
public final class Seeds {
  private static final long GOLDEN_GAMMA = 0x9E3779B97F4A7C15L;
  private static final long FIRST_MIX = 0xBF58476D1CE4E5B9L;
  private static final long SECOND_MIX = 0x94D049BB133111EBL;
  private static final int FIRST_SHIFT = 30;
  private static final int SECOND_SHIFT = 27;
  private static final int LAST_SHIFT = 31;
  private static final int MANTISSA_SHIFT = 11;
  private static final double MANTISSA_UNIT = 0x1.0p-53;
  private static final int FLOAT_SHIFT = 40;
  private static final float FLOAT_UNIT = 0x1.0p-24f;

  private Seeds() {
    // Intentionally empty
  }

  /** A number between 0 included and 1 excluded for this seed and these indices. */
  public static double unit(final long seed, final long first, final long second) {
    return (mix(mix(mix(seed) ^ first) ^ second) >>> MANTISSA_SHIFT) * MANTISSA_UNIT;
  }

  /**
   * A float between 0 included and 1 excluded for this seed and these indices. Casting
   * {@link #unit} to a float would round the numbers closest to 1 up to 1.
   */
  public static float fraction(final long seed, final long first, final long second) {
    return (mix(mix(mix(seed) ^ first) ^ second) >>> FLOAT_SHIFT) * FLOAT_UNIT;
  }

  /** Another seed derived from this one, for a separate stream of random numbers. */
  public static long derive(final long seed, final long stream) {
    return mix(seed ^ mix(stream));
  }

  private static long mix(final long value) {
    long mixed = value + GOLDEN_GAMMA;
    mixed = (mixed ^ (mixed >>> FIRST_SHIFT)) * FIRST_MIX;
    mixed = (mixed ^ (mixed >>> SECOND_SHIFT)) * SECOND_MIX;
    return mixed ^ (mixed >>> LAST_SHIFT);
  }
}
