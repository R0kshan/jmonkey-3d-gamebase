package org.project.r0kshan.menu;

import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/** A row that runs an action on a left click, while it is enabled. */
public record MenuButton(Supplier<String> caption, BooleanSupplier enabled, Runnable action)
    implements MenuItem {
  /** A button that is always enabled. */
  public static MenuButton always(final String caption, final Runnable action) {
    return new MenuButton(() -> caption, () -> true, action);
  }

  /** A button that is enabled only while the condition holds. */
  public static MenuButton when(final String caption, final BooleanSupplier enabled,
      final Runnable action) {
    return new MenuButton(() -> caption, enabled, action);
  }

  @Override
  public String label() {
    return caption.get();
  }

  @Override
  public String value() {
    return "";
  }

  @Override
  public boolean isEnabled() {
    return enabled.getAsBoolean();
  }

  @Override
  public void press(final boolean forward) {
    if (forward && isEnabled()) {
      action.run();
    }
  }
}
