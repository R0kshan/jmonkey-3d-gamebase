package org.project.r0kshan.landscape;

import java.io.Serializable;

/** Where a kind of scenery can stand: no steeper than so many degrees, between two heights. */
public record Footing(float steepest, float lowest, float highest) implements Serializable {
  /** Ground anywhere up to this slope. */
  public static Footing upTo(final float steepest) {
    return new Footing(steepest, Float.NEGATIVE_INFINITY, Float.POSITIVE_INFINITY);
  }

  /** Whether ground of this height and slope suits it. */
  public boolean suits(final float height, final float slope) {
    return slope <= steepest && height >= lowest && height <= highest;
  }
}
