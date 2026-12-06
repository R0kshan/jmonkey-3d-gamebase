package org.project.r0kshan.climb;

/**
 * The player's climbing controls this frame.
 *
 * @param moving a movement key is held: running into a ledge or climbing wall grabs it
 * @param vertical on a climbing wall: 1 to climb up, -1 to climb down, 0 to stay
 * @param sideways shimmy or climb direction: 1 to the character's left, -1 to its right
 * @param drop let go of a ledge
 */
public record ClimbInput(boolean moving, float vertical, float sideways, boolean drop) {
}
