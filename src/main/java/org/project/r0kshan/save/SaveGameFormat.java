package org.project.r0kshan.save;

import java.util.Arrays;
import java.util.Properties;
import java.util.Set;
import java.util.stream.Collectors;

/** Writes a {@link SaveGame} as text properties, and checks it when reading it back. */
public class SaveGameFormat implements SaveFormat<SaveGame> {
  private static final String FEET = "feet";
  private static final String FACING = "facing";
  private static final String COLLECTED = "collected";
  private static final String WORLD = "world";
  private static final String FIRST_WORLD = "0";
  private static final String SEPARATOR = ",";
  private static final int AXES = 3;
  private static final int LEVEL_AXES = 2;

  /** Creates the format. */
  public SaveGameFormat() {
    super();
    // Stateless: every game is written and read the same way
  }

  @Override
  public void write(final SaveGame game, final Properties properties) {
    properties.setProperty(FEET,
        game.feetX() + SEPARATOR + game.feetY() + SEPARATOR + game.feetZ());
    properties.setProperty(FACING, game.facingX() + SEPARATOR + game.facingZ());
    properties.setProperty(COLLECTED, game.collected().stream().sorted().map(String::valueOf)
        .collect(Collectors.joining(SEPARATOR)));
    properties.setProperty(WORLD, Long.toString(game.world()));
  }

  @Override
  public SaveGame read(final Properties properties) {
    final float[] feet = numbers(properties.getProperty(FEET), AXES);
    final float[] facing = numbers(properties.getProperty(FACING), LEVEL_AXES);
    return new SaveGame(feet[0], feet[1], feet[2], facing[0], facing[1],
        indices(properties.getProperty(COLLECTED, "")),
        seedOf(properties.getProperty(WORLD, FIRST_WORLD)));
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

  private static long seedOf(final String text) {
    return Long.parseLong(text.trim());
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
