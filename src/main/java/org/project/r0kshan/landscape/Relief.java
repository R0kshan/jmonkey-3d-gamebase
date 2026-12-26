package org.project.r0kshan.landscape;

/**
 * The land's relief: rolling hills, and mountains rising out of them, each as high as its height
 * at most, with features about as wide as its size, in metres.
 */
public record Relief(float hillHeight, float hillSize, float mountainHeight, float mountainSize) {
  /** Checks that the relief makes sense. */
  public Relief {
    if (hillHeight < 0 || mountainHeight < 0 || hillSize <= 0 || mountainSize <= 0) {
      throw new IllegalArgumentException("heights must not be negative, sizes must be positive");
    }
  }
}
