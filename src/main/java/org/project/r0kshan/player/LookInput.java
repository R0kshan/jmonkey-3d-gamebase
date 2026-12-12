package org.project.r0kshan.player;

/** What turns the camera: the mouse with its settings, and a gamepad's look stick. */
public interface LookInput {
  /** Whether the mouse should tilt the camera up and down now. */
  boolean isTilting();

  /** How much the mouse turns the camera: 1 is the default feel. */
  float mouseScale();

  /** Whether up and down are swapped, for the mouse and the stick. */
  boolean isInvertedY();

  /** How far the look stick turns the camera this frame: right positive, from -1 to 1. */
  float stickTurn();

  /** How far the look stick tilts the camera this frame: up positive, from -1 to 1. */
  float stickTilt();
}
