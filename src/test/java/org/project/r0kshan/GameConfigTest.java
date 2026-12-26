package org.project.r0kshan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Properties;
import org.junit.jupiter.api.Test;

/** The developer configuration: the shipped file is read, and anything else falls back. */
public class GameConfigTest {
  @Test
  public void testTheShippedFileSetsTheLandscapeCells() {
    assertTrue(GameConfig.number("landscape.cells", 0) > 0);
  }

  @Test
  public void AMissingKeyFallsBack() {
    assertEquals(7, GameConfig.number(new Properties(), "no.such.key", 7));
  }

  @Test
  public void AValueThatIsNotANumberFallsBack() {
    final Properties values = new Properties();
    values.setProperty("broken", "seven");
    assertEquals(7, GameConfig.number(values, "broken", 7));
  }
}