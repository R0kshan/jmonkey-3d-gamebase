package org.project.r0kshan.save;

import java.time.Instant;

/**
 * A saved game in its numbered slot, with when it was saved.
 *
 * @param <T> the saved game
 */
public record SaveSlot<T>(int number, Instant savedAt, T game) {
}
