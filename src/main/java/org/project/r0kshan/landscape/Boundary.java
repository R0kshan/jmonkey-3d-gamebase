package org.project.r0kshan.landscape;

/**
 * The edge of the world: what the land turns into there, over how many metres and how high or
 * deep, and how much the world's outline wanders in and out (0 a circle, up to 1).
 */
public record Boundary(WorldEdge edge, float width, float height, float variation) {
  /** Checks that the edge makes sense. */
  public Boundary {
    if (edge == null || width <= 0 || height < 0 || variation < 0 || variation >= 1) {
      throw new IllegalArgumentException("needs an edge, a positive width, a height not below 0"
          + " and a variation from 0 up to 1");
    }
  }
}
