package org.project.r0kshan.climb;

/** The player's climbing controls this frame. */
public record ClimbInput(boolean moving, float vertical, float sideways, boolean drop) {
}
