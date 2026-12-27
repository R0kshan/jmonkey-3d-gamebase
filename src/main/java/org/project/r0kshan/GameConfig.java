package org.project.r0kshan;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;
import lombok.extern.log4j.Log4j2;

/**
 * The game's developer configuration, read from {@code game.properties} on the classpath: values
 * the developer changes with the game, not the player. A key that is missing or not a whole number
 * falls back to the value its caller names.
 */
@Log4j2
public final class GameConfig {
  private static final String SHIPPED_FILE = "/game.properties";
  private static final Properties VALUES = shipped();

  private GameConfig() {
    // Intentionally empty
  }

  /** The whole number behind a key of the shipped file, or the fallback. */
  public static int number(final String key, final int fallback) {
    return number(VALUES, key, fallback);
  }

  /* default */ static int number(final Properties values, final String key,
      final int fallback) {
    final String value = values.getProperty(key);
    int parsed = fallback;
    try {
      if (value != null) {
        parsed = Integer.parseInt(value.trim());
      }
    } catch (NumberFormatException e) {
      log.warn("{} is not a whole number ({}), using {}", key, value, fallback);
    }
    return parsed;
  }

  private static Properties shipped() {
    final Properties values = new Properties();
    try (InputStream stream = GameConfig.class.getResourceAsStream("/test-game.properties")) {
      if (stream != null) {
        values.load(stream);
      } else {
        try (InputStream main = GameConfig.class.getResourceAsStream(SHIPPED_FILE)) {
          if (main != null) {
            values.load(main);
          }
        }
      }
    } catch (IOException e) {
      log.warn("Reading game properties failed, using the defaults: {}", e.getMessage());
    }
    return values;
  }
}