package org.project.r0kshan.menu;

import com.jme3.math.Vector2f;
import junit.framework.TestCase;

public class MenuLayoutTest extends TestCase {
  private final MenuLayout layout = new MenuLayout(1280, 720, 4);

  private Vector2f middleOf(final int row) {
    return new Vector2f(layout.rowLeft() + layout.rowWidth() / 2,
        layout.rowBottom(row) + MenuLayout.ROW_HEIGHT / 2);
  }

  public void testEachRowIsFoundAtItsMiddle() {
    for (int row = 0; row < 4; row++) {
      assertEquals(row, layout.rowAt(middleOf(row)));
    }
  }

  public void testGapBetweenRowsIsNoRow() {
    final Vector2f gap = middleOf(0).setY(layout.rowBottom(0) - MenuLayout.ROW_GAP / 2);
    assertEquals(-1, layout.rowAt(gap));
  }

  public void testBesideTheRowsIsNoRow() {
    assertEquals(-1, layout.rowAt(middleOf(1).setX(layout.rowLeft() - 1)));
  }

  public void testColumnIsCentred() {
    assertEquals(layout.screenWidth() - layout.rowWidth(), 2 * layout.rowLeft(), 1e-3f);
  }

  public void testColumnFitsOnTheScreen() {
    assertTrue(layout.top() < 720 && layout.rowBottom(3) > 0);
  }

  public void testRowsShrinkOnNarrowScreens() {
    assertEquals(280f, new MenuLayout(320, 480, 1).rowWidth(), 1e-3f);
  }
}
