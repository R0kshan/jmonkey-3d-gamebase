package org.project.r0kshan.menu;

import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/**
 * A row that runs an action on a left click, while it is enabled. A button with a detail shows its
 * caption on the left and the detail on the right; otherwise the caption is centred.
 */
public record MenuButton(Supplier<String> caption, Supplier<String> detail,
    BooleanSupplier enabled, Runnable action) implements MenuItem {
  /** A button that is always enabled. */
  public static MenuButton always(final String caption, final Runnable action) {
    return new MenuButton(() -> caption, () -> "", () -> true, action);
  }

  /** A button that is enabled only while the condition holds. */
  public static MenuButton when(final String caption, final BooleanSupplier enabled,
      final Runnable action) {
    return new MenuButton(() -> caption, () -> "", enabled, action);
  }

  /** A button that is always enabled, with a detail on its right. */
  public static MenuButton detailed(final String caption, final String detail,
      final Runnable action) {
    return new MenuButton(() -> caption, () -> detail, () -> true, action);
  }

  @Override
  public String label() {
    return caption.get();
  }

  @Override
  public String value() {
    return detail.get();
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
