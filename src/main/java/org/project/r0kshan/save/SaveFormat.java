package org.project.r0kshan.save;

import java.util.Properties;

/**
 * How one kind of saved game is written to, and read from, the properties of a save slot.
 *
 * @param <T> the saved game
 */
public interface SaveFormat<T> {
  /** Writes the game into these properties; keys starting with "slot." are reserved. */
  void write(T game, Properties properties);

  /** Reads a game back; throws {@link IllegalArgumentException} when the data is not valid. */
  T read(Properties properties);
}
