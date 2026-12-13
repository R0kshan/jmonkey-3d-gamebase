package org.project.r0kshan.player;

/**
 * How fast the character runs in m/s, how many times faster it sprints, and its physics capsule:
 * radius and height (feet to head) in metres, and mass in kilograms.
 */
public record CharacterBody(float runSpeed, float sprintFactor, float capsuleRadius,
    float capsuleHeight, float mass) {
  /** A person-sized character that runs at 6 m/s and sprints 60% faster. */
  public static final CharacterBody DEFAULT = new CharacterBody(6f, 1.6f, 0.4f, 1.7f, 80f);
}
