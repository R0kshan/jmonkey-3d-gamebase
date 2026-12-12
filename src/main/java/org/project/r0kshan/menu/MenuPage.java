package org.project.r0kshan.menu;

import java.util.List;

/** A screen of the menu: a title over rows, and what Escape does when it is the first page. */
public record MenuPage(String title, List<MenuItem> items, Runnable onEscape) {
  /** Copies the rows so the page cannot change underneath the menu. */
  public MenuPage {
    items = List.copyOf(items);
  }

  /** What the page shows now, row by row: two equal snapshots look the same on screen. */
  public List<String> snapshot() {
    return items.stream().map(item -> item.label() + "\t" + item.value() + "\t"
        + item.isEnabled()).toList();
  }

  /**
   * The next enabled row from this one, going down (step 1) or up (step -1) and wrapping round;
   * from no row (-1), the first or last. Stays put when no other row is enabled.
   */
  public int nextEnabled(final int from, final int step) {
    final int start = from < 0 && step < 0 ? 0 : from;
    int found = from;
    for (int tries = 1; tries <= items.size() && found == from; tries++) {
      final int candidate = Math.floorMod(start + step * tries, items.size());
      if (items.get(candidate).isEnabled()) {
        found = candidate;
      }
    }
    return found;
  }
}
