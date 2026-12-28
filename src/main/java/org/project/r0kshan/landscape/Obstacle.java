package org.project.r0kshan.landscape;

/** What a piece of scenery blocks the player with. */
public enum Obstacle {
  /** Nothing: the player walks through it, like grass and flowers. */
  NONE,
  /** Its trunk: an upright cylinder at its base. */
  TRUNK,
  /** Its whole shape, as a solid rock. */
  ROCK
}
