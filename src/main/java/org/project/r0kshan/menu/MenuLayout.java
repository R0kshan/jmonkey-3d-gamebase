package org.project.r0kshan.menu;

import com.jme3.math.Vector2f;
import com.jme3.renderer.Camera;

/**
 * Where a page's title and rows go on a screen of a given size, in GUI coordinates (y up): a column
 * centred both ways, shrunk to fit when the page has too many rows for the screen's height.
 */
public record MenuLayout(float screenWidth, float screenHeight, int rows) {
  /** Height of a row, in pixels. */
  public static final float ROW_HEIGHT = 44f;
  /** Space between rows, in pixels. */
  public static final float ROW_GAP = 10f;
  /** Space taken by the title above the first row, in pixels. */
  public static final float TITLE_SPACE = 90f;
  private static final float MAX_ROW_WIDTH = 560f;
  private static final float SIDE_MARGIN = 20f;
  private static final float HEIGHT_MARGIN = 20f;

  /** The layout of a page on the screen this camera renders; no rows without a page. */
  public static MenuLayout forPage(final Camera camera, final MenuPage page) {
    return new MenuLayout((float) camera.getWidth(), (float) camera.getHeight(),
        page == null ? 0 : page.items().size());
  }

  /** Width of every row. */
  public float rowWidth() {
    return Math.min(MAX_ROW_WIDTH, screenWidth - 2 * SIDE_MARGIN);
  }

  /** Left edge of every row. */
  public float rowLeft() {
    return (screenWidth - rowWidth()) / 2;
  }

  /** How much the page shrinks to fit the screen's height: 1 when it fits at full size. */
  public float scale() {
    final float height = TITLE_SPACE + rows * ROW_HEIGHT + Math.max(0, rows - 1) * ROW_GAP;
    return Math.min(1f, (screenHeight - 2 * HEIGHT_MARGIN) / height);
  }

  /** Height of every row, once shrunk to fit. */
  public float rowHeight() {
    return ROW_HEIGHT * scale();
  }

  /** Top of the title. */
  public float top() {
    final float height = TITLE_SPACE + rows * ROW_HEIGHT + Math.max(0, rows - 1) * ROW_GAP;
    return (screenHeight + height * scale()) / 2;
  }

  /** Bottom edge of a row, counting from 0 at the top. */
  public float rowBottom(final int row) {
    return top() - (TITLE_SPACE + row * (ROW_HEIGHT + ROW_GAP) + ROW_HEIGHT) * scale();
  }

  /** The row under a point, or -1 when the point is between or outside the rows. */
  public int rowAt(final Vector2f point) {
    int found = -1;
    final boolean across = point.x >= rowLeft() && point.x <= rowLeft() + rowWidth();
    for (int row = 0; across && row < rows; row++) {
      final float bottom = rowBottom(row);
      if (point.y >= bottom && point.y <= bottom + rowHeight()) {
        found = row;
      }
    }
    return found;
  }
}
