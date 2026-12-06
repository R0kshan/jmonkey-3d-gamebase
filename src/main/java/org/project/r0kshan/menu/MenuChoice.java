package org.project.r0kshan.menu;

import java.util.List;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

/** A row that cycles through named values: a left click picks the next, a right click the last. */
public record MenuChoice(String label, List<String> choices, IntSupplier selected,
    IntConsumer select) implements MenuItem {
  /** Copies the choices so the row cannot change underneath the menu. */
  public MenuChoice {
    choices = List.copyOf(choices);
  }

  @Override
  public String value() {
    return "<  " + choices.get(selected.getAsInt()) + "  >";
  }

  @Override
  public boolean isEnabled() {
    return true;
  }

  @Override
  public void press(final boolean forward) {
    final int step = forward ? 1 : -1;
    select.accept(Math.floorMod(selected.getAsInt() + step, choices.size()));
  }
}
