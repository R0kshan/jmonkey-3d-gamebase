package org.project.r0kshan.player;

import org.project.r0kshan.climb.ClimbSettings;

/**
 * How fast the character runs in m/s, how many times faster it sprints, and its physics capsule:
 * radius and height (feet to head) in metres, and mass in kilograms; and how it climbs.
 */
public record CharacterBody(float runSpeed, float sprintFactor, float capsuleRadius,
    float capsuleHeight, float mass, ClimbSettings climbing) {
  /** A person-sized character that runs at 6 m/s and sprints 60% faster. */
  public static final CharacterBody DEFAULT =
      new CharacterBody(6f, 1.6f, 0.4f, 1.7f, 80f, ClimbSettings.DEFAULT);

  /** The same body, climbing with these settings. */
  public CharacterBody withClimbing(final ClimbSettings settings) {
    return new CharacterBody(runSpeed, sprintFactor, capsuleRadius, capsuleHeight, mass,
        settings);
  }
}
