package org.project.r0kshan.landscape;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.project.r0kshan.GameConfig;

/** The game's landscape follows the developer configuration: its width and how finely it is cut. */
public class LandscapeShapeTest {
  @Test
  void testTheLandIsAsWideAsTheConfiguredSize() {
    final LandscapeShape shape = LandscapeShape.defaults(1L);
    assertEquals((float) GameConfig.number("landscape.size", 400), shape.size(), 0.01f);
  }

  @Test
  void testTheCellsAreCutAcrossThatWidth() {
    final LandscapeShape shape = LandscapeShape.defaults(1L);
    assertEquals((float) GameConfig.number("landscape.cells", 200), shape.size() / shape.cellSize(), 1f);
  }
}