package org.project.r0kshan.landscape;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Noise and seeded numbers: repeatable, in range, and different for different seeds. */
public class NoiseTest {
  @Test
  public void testNoiseStaysBetweenMinusOneAndOne() {
    final Noise noise = new Noise(5);
    for (float east = -20f; east < 20f; east += 0.37f) {
      for (float north = -20f; north < 20f; north += 0.41f) {
        final float value = noise.fractal(east, north, 4);
        assertTrue(value >= -1f && value <= 1f, "noise " + value);
      }
    }
  }

  @Test
  public void testNoiseIsZeroOnTheGrid() {
    assertEquals(0f, new Noise(5).value(3f, -7f), 1e-6f);
  }

  @Test
  public void testTheSameSeedGivesTheSameNoise() {
    assertEquals(new Noise(9).value(1.3f, 2.7f), new Noise(9).value(1.3f, 2.7f));
    assertNotEquals(new Noise(9).value(1.3f, 2.7f), new Noise(10).value(1.3f, 2.7f));
  }

  @Test
  public void testSeededNumbersAreRepeatableAndInRange() {
    final double first = Seeds.unit(1, 2, 3);
    assertEquals(first, Seeds.unit(1, 2, 3));
    assertNotEquals(first, Seeds.unit(1, 2, 4));
    for (int index = 0; index < 1000; index++) {
      final double value = Seeds.unit(index, index * 7L, 11);
      assertTrue(value >= 0 && value < 1);
    }
  }
}
