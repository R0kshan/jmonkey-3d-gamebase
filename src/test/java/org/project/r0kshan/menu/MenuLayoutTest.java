package org.project.r0kshan.menu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.jme3.math.Vector2f;
import org.junit.jupiter.api.Test;

public class MenuLayoutTest {
  private final MenuLayout layout = new MenuLayout(1280, 720, 4);

  private Vector2f middleOf(final int row) {
    return new Vector2f(layout.rowLeft() + layout.rowWidth() / 2,
        layout.rowBottom(row) + layout.rowHeight() / 2);
  }

  @Test
  public void testEachRowIsFoundAtItsMiddle() {
    for (int row = 0; row < 4; row++) {
      assertEquals(row, layout.rowAt(middleOf(row)));
    }
  }

  @Test
  public void testGapBetweenRowsIsNoRow() {
    final Vector2f gap = middleOf(0).setY(layout.rowBottom(0) - MenuLayout.ROW_GAP / 2);
    assertEquals(-1, layout.rowAt(gap));
  }

  @Test
  public void testBesideTheRowsIsNoRow() {
    assertEquals(-1, layout.rowAt(middleOf(1).setX(layout.rowLeft() - 1)));
  }

  @Test
  public void testColumnIsCentred() {
    assertEquals(layout.screenWidth() - layout.rowWidth(), 2 * layout.rowLeft(), 1e-3f);
  }

  @Test
  public void testColumnFitsOnTheScreen() {
    assertTrue(layout.top() < 720 && layout.rowBottom(3) > 0);
  }

  @Test
  public void testAShortPageKeepsItsFullSize() {
    assertEquals(1f, layout.scale(), 0f);
  }

  @Test
  public void testATallPageShrinksToFitTheScreen() {
    final MenuLayout tall = new MenuLayout(1280, 720, 20);
    assertTrue(tall.scale() < 1f && tall.top() <= 720 && tall.rowBottom(19) >= 0);
  }

  @Test
  public void testRowsOfAShrunkPageAreStillFoundAtTheirMiddle() {
    final MenuLayout tall = new MenuLayout(1280, 720, 20);
    final Vector2f middle = new Vector2f(640, tall.rowBottom(12) + tall.rowHeight() / 2);
    assertEquals(12, tall.rowAt(middle));
  }

  @Test
  public void testRowsShrinkOnNarrowScreens() {
    assertEquals(280f, new MenuLayout(320, 480, 1).rowWidth(), 1e-3f);
  }
}
