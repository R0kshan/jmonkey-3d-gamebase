package org.project.r0kshan.landscape;

/**
 * The land's relief: rolling hills, and mountains rising out of them at random places, each as
 * high as its height at most and with its foot about as far out as its size, in metres.
 */
public record Relief(float hillHeight, float hillSize, float mountainHeight, float mountainSize) {
  /** Checks that the relief makes sense. */
  public Relief {
    if (hillHeight < 0 || mountainHeight < 0 || hillSize <= 0 || mountainSize <= 0) {
      throw new IllegalArgumentException("heights must not be negative, sizes must be positive");
    }
  }
}
