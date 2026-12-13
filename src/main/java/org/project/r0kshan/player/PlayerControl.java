package org.project.r0kshan.player;

/**
 * What the player does with the character and the camera. A game tells {@link PlayerInput} which
 * of its own actions plays each part.
 */
public enum PlayerControl {
  FORWARD,
  BACKWARD,
  LEFT,
  RIGHT,
  SPRINT,
  JUMP,
  TILT_CAMERA,
  LOOK_LEFT,
  LOOK_RIGHT,
  LOOK_UP,
  LOOK_DOWN
}
