package org.project.r0kshan.menu;

import java.util.function.Predicate;

/**
 * What the player asks of a menu, from whatever key, button or click it came: where it moves the
 * highlight, and whether it presses the highlighted row.
 */
public enum MenuCommand {
  /** Moves the highlight to the enabled row above. */
  ABOVE((page, focus, pointed) -> page.nextEnabled(focus, -1), item -> false, true),
  /** Moves the highlight to the enabled row below. */
  BELOW((page, focus, pointed) -> page.nextEnabled(focus, 1), item -> false, true),
  /** Picks the previous value of the highlighted choice. */
  PREVIOUS(FocusMove.STAY, MenuChoice.class::isInstance, false),
  /** Picks the next value of the highlighted choice. */
  NEXT(FocusMove.STAY, MenuChoice.class::isInstance, true),
  /** Presses the highlighted row. */
  CONFIRM(FocusMove.STAY, item -> true, true),
  /** Presses the row under the mouse. */
  CLICK(FocusMove.POINTED, item -> true, true),
  /** Presses the row under the mouse backwards: a choice goes to its previous value. */
  CLICK_BACK(FocusMove.POINTED, item -> true, false);

  private final FocusMove move;
  private final Predicate<MenuItem> pressing;
  private final boolean forward;

  MenuCommand(final FocusMove move, final Predicate<MenuItem> pressing, final boolean forward) {
    this.move = move;
    this.pressing = pressing;
    this.forward = forward;
  }

  /** The row highlighted after this command, given the one before and the one under the mouse. */
  /* default */ int refocus(final MenuPage page, final int focus, final int pointed) {
    return move.refocus(page, focus, pointed);
  }

  /** Whether this command presses the highlighted row. */
  /* default */ boolean presses(final MenuItem item) {
    return pressing.test(item);
  }

  /** Whether a press goes forward: a left click, or the next value of a choice. */
  /* default */ boolean isForward() {
    return forward;
  }

  /** Where a command moves the highlight. */
  @FunctionalInterface
  private interface FocusMove {
    /** Keeps the highlight where it is. */
    FocusMove STAY = (page, focus, pointed) -> focus;
    /** Moves the highlight to the row under the mouse. */
    FocusMove POINTED = (page, focus, pointed) -> pointed;

    int refocus(MenuPage page, int focus, int pointed);
  }
}
