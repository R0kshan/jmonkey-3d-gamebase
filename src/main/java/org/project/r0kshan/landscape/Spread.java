package org.project.r0kshan.landscape;

import java.io.Serializable;

/**
 * How a kind of scenery is spread over the land: one chance per square of this many metres, the
 * chance of a plant or rock in each, how strongly they gather in clumps (0 evenly, 1 only in
 * clumps), and how much their size varies (0 all alike, 0.5 from half to one and a half times).
 */
public record Spread(float spacing, float chance, float clumping, float sizeVariation)
    implements Serializable {
  /** Checks that the spread makes sense. */
  public Spread {
    if (spacing <= 0 || chance < 0 || chance > 1 || clumping < 0 || clumping > 1
        || sizeVariation < 0 || sizeVariation >= 1) {
      throw new IllegalArgumentException("needs a positive spacing, and a chance, clumping and"
          + " size variation between 0 and 1");
    }
  }
}
