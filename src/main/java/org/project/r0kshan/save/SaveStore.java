package org.project.r0kshan.save;

import com.jme3.system.JmeSystem;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Optional;
import java.util.Properties;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.extern.log4j.Log4j2;

/** Keeps a single saved game in a properties file. */
@Log4j2
public class SaveStore {
  private static final String FEET = "feet";
  private static final String FACING = "facing";
  private static final String COLLECTED = "collected";
  private static final String SEPARATOR = ",";
  private static final int AXES = 3;
  private static final int LEVEL_AXES = 2;

  private final Path file;

  /** Creates a store that reads and writes this file. */
  public SaveStore(final Path file) {
    this.file = file;
  }

  /** The store in the user's jME storage folder, shared by every run of the game. */
  public static SaveStore inUserStorage() {
    return new SaveStore(JmeSystem.getStorageFolder().toPath()
        .resolve("Gamebase").resolve("savegame.properties"));
  }

  /** The saved game, or empty when there is none or it cannot be read. */
  public Optional<SaveGame> load() {
    Optional<SaveGame> save = Optional.empty();
    if (Files.isRegularFile(file)) {
      try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
        final Properties properties = new Properties();
        properties.load(reader);
        save = Optional.of(parse(properties));
      } catch (IOException | IllegalArgumentException e) {
        log.warn("Ignoring unreadable save {}: {}", file, e.getMessage());
      }
    }
    return save;
  }

  /** Replaces the saved game. */
  public void save(final SaveGame game) throws IOException {
    final Properties properties = new Properties();
    properties.setProperty(FEET,
        game.feetX() + SEPARATOR + game.feetY() + SEPARATOR + game.feetZ());
    properties.setProperty(FACING, game.facingX() + SEPARATOR + game.facingZ());
    properties.setProperty(COLLECTED, game.collected().stream().sorted().map(String::valueOf)
        .collect(Collectors.joining(SEPARATOR)));
    final Path folder = file.toAbsolutePath().getParent();
    if (folder != null) {
      Files.createDirectories(folder);
    }
    try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
      properties.store(writer, "Gamebase save");
    }
  }

  private static SaveGame parse(final Properties properties) {
    final float[] feet = numbers(properties.getProperty(FEET), AXES);
    final float[] facing = numbers(properties.getProperty(FACING), LEVEL_AXES);
    return new SaveGame(feet[0], feet[1], feet[2], facing[0], facing[1],
        indices(properties.getProperty(COLLECTED, "")));
  }

  private static float[] numbers(final String text, final int count) {
    if (text == null) {
      throw new IllegalArgumentException("missing value");
    }
    final String[] parts = text.split(SEPARATOR);
    if (parts.length != count) {
      throw new IllegalArgumentException("expected " + count + " numbers: " + text);
    }
    final float[] values = new float[count];
    for (int index = 0; index < count; index++) {
      values[index] = Float.parseFloat(parts[index].trim());
      if (!Float.isFinite(values[index])) {
        throw new IllegalArgumentException("not a finite number: " + text);
      }
    }
    return values;
  }

  private static Set<Integer> indices(final String text) {
    final Set<Integer> indices = Arrays.stream(text.split(SEPARATOR)).map(String::trim)
        .filter(part -> !part.isEmpty()).map(Integer::valueOf).collect(Collectors.toSet());
    if (indices.stream().anyMatch(index -> index < 0)) {
      throw new IllegalArgumentException("negative collectible index: " + text);
    }
    return indices;
  }
}
