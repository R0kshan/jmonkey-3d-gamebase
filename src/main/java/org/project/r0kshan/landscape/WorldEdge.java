package org.project.r0kshan.landscape;

/**
 * What the land turns into towards the edge of the world, where an invisible wall stops the
 * player.
 */
public enum WorldEdge {
  /** The land rises into steep mountains that close the world in. */
  MOUNTAINS {
    @Override
    public float shape(final float height, final float edge, final float edgeHeight) {
      return height + edgeHeight * edge * edge;
    }
  },
  /** The relief flattens out into a plain. */
  PLAINS {
    @Override
    public float shape(final float height, final float edge, final float edgeHeight) {
      return height * (1 - edge);
    }
  },
  /** The land falls away into a deep valley. */
  DROP {
    @Override
    public float shape(final float height, final float edge, final float edgeHeight) {
      return height * (1 - edge) - edgeHeight * edge;
    }
  };

  /**
   * The height of the land at a point, from its height inside the world, how far the point is into
   * the edge (0 inside, 1 at the edge) and how high or deep the edge is.
   */
  public abstract float shape(float height, float edge, float edgeHeight);
}
