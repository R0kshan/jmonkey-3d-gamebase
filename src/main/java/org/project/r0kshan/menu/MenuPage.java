package org.project.r0kshan.menu;

import java.util.List;

/** A screen of the menu: a title over rows, and what Escape does when it is the first page. */
public record MenuPage(String title, List<MenuItem> items, Runnable onEscape) {
  /** Copies the rows so the page cannot change underneath the menu. */
  public MenuPage {
    items = List.copyOf(items);
  }
}
