package org.project.r0kshan.menu;

/** A row of a menu page. */
public sealed interface MenuItem permits MenuButton, MenuChoice {
  /** The text on the left of the row. */
  String label();

  /** The text on the right of the row; empty for buttons. */
  String value();

  /** Whether pressing it does anything; disabled rows are greyed out. */
  boolean isEnabled();

  /** Reacts to a click: a left click goes forward, a right click back. */
  void press(boolean forward);
}
