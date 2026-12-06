package org.project.r0kshan.climb;

/**
 * The player's climbing controls this frame.
 *
 * @param moving a movement key is held: running into a ledge grabs it
 * @param sideways shimmy direction while hanging: 1 to the character's left, -1 to its right,
 *     0 to stay
 * @param drop let go of the ledge
 */
public record ClimbInput(boolean moving, float sideways, boolean drop) {
}
