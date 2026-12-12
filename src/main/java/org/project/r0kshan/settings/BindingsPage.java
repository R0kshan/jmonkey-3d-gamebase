package org.project.r0kshan.settings;

import java.util.Arrays;
import java.util.Optional;
import java.util.function.IntFunction;
import java.util.stream.Stream;
import org.project.r0kshan.input.ControlAction;
import org.project.r0kshan.input.ControlBindings;
import org.project.r0kshan.input.Controls;
import org.project.r0kshan.menu.MenuButton;
import org.project.r0kshan.menu.MenuItem;
import org.project.r0kshan.menu.MenuPage;
import org.project.r0kshan.menu.MenuScreen;

/**
 * The key bindings page for any game's actions: one row per action the player may rebind, showing
 * its keys and buttons. Pressing a row waits for the next key, mouse button or gamepad input;
 * Escape cancels. Reset puts every action back to its defaults.
 *
 * @param <A> the game's actions
 */
public class BindingsPage<A extends Enum<A> & ControlAction> {
  /** What a row shows while it waits for a key. */
  public static final String WAITING = "Press a key or button...";

  private final MenuScreen menu;
  private final Controls<A> controls;
  private final Class<A> actions;
  private final IntFunction<String> keyNames;
  private final Runnable changed;
  private Optional<A> capturing = Optional.empty();

  /**
   * Creates the page for these controls; keys are named by the keyboard's layout, and the
   * changed action runs after each change, to keep the bindings.
   */
  public BindingsPage(final MenuScreen menu, final Controls<A> controls, final Class<A> actions,
      final IntFunction<String> keyNames, final Runnable changed) {
    this.menu = menu;
    this.controls = controls;
    this.actions = actions;
    this.keyNames = keyNames;
    this.changed = changed;
  }

  /** The page: one row per rebindable action, then Reset to defaults and Back. */
  public MenuPage page() {
    final ControlBindings<A> bindings = controls.getBindings();
    final Stream<MenuItem> rows = Arrays.stream(actions.getEnumConstants())
        .filter(ControlAction::isRebindable)
        .map(action -> new MenuButton(action::getLabel,
            () -> capturing.filter(action::equals).map(any -> WAITING)
                .orElseGet(() -> bindings.describe(action, keyNames)),
            () -> true, () -> waitFor(action)));
    final Stream<MenuItem> buttons = Stream.of(
        MenuButton.always("Reset to defaults", () -> {
          bindings.resetToDefaults();
          changed.run();
        }),
        MenuButton.always("Back", menu::back));
    return new MenuPage("Key bindings", Stream.concat(rows, buttons).toList(), menu::back);
  }

  private void waitFor(final A action) {
    capturing = Optional.of(action);
    controls.capture(binding -> {
      controls.getBindings().rebind(action, binding);
      capturing = Optional.empty();
      changed.run();
    }, () -> capturing = Optional.empty());
  }
}
