package org.project.r0kshan.menu;

/**
 * What the player asks of a menu, from whatever key, button or click it came: where it moves the
 * highlight, and whether it presses the highlighted row.
 */
public enum MenuCommand {
  /** Moves the highlight to the enabled row above. */
  ABOVE {
    @Override
    /* default */ int refocus(final MenuPage page, final int focus, final int pointed) {
      return page.nextEnabled(focus, -1);
    }
  },
  /** Moves the highlight to the enabled row below. */
  BELOW {
    @Override
    /* default */ int refocus(final MenuPage page, final int focus, final int pointed) {
      return page.nextEnabled(focus, 1);
    }
  },
  /** Picks the previous value of the highlighted choice. */
  PREVIOUS {
    @Override
    /* default */ boolean presses(final MenuItem item) {
      return item instanceof MenuChoice;
    }

    @Override
    /* default */ boolean isForward() {
      return false;
    }
  },
  /** Picks the next value of the highlighted choice. */
  NEXT {
    @Override
    /* default */ boolean presses(final MenuItem item) {
      return item instanceof MenuChoice;
    }
  },
  /** Presses the highlighted row. */
  CONFIRM {
    @Override
    /* default */ boolean presses(final MenuItem item) {
      return true;
    }
  },
  /** Presses the row under the mouse. */
  CLICK {
    @Override
    /* default */ int refocus(final MenuPage page, final int focus, final int pointed) {
      return pointed;
    }

    @Override
    /* default */ boolean presses(final MenuItem item) {
      return true;
    }
  },
  /** Presses the row under the mouse backwards: a choice goes to its previous value. */
  CLICK_BACK {
    @Override
    /* default */ int refocus(final MenuPage page, final int focus, final int pointed) {
      return pointed;
    }

    @Override
    /* default */ boolean presses(final MenuItem item) {
      return true;
    }

    @Override
    /* default */ boolean isForward() {
      return false;
    }
  };

  /** The row highlighted after this command, given the one before and the one under the mouse. */
  /* default */ int refocus(final MenuPage page, final int focus, final int pointed) {
    return focus;
  }

  /** Whether this command presses the highlighted row. */
  /* default */ boolean presses(final MenuItem item) {
    return false;
  }

  /** Whether a press goes forward: a left click, or the next value of a choice. */
  /* default */ boolean isForward() {
    return true;
  }
}
