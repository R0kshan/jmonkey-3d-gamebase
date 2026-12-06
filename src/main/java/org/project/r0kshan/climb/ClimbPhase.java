package org.project.r0kshan.climb;

/**
 * What the character is doing on a ledge.
 */
public enum ClimbPhase {
  /** Not climbing: walking, running and jumping as usual. */
  NONE,
  /** Hanging still from a ledge by the hands. */
  HANGING,
  /** Hanging and moving sideways along the ledge. */
  SHIMMYING,
  /** Pulling up from the ledge, or climbing straight onto a low one, to stand on top. */
  CLIMBING_UP
}
