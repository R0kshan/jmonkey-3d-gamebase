package org.project.r0kshan.input;

import com.jme3.system.AppSettings;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.IntFunction;
import java.util.stream.Collectors;
import lombok.extern.log4j.Log4j2;

/**
 * Which bindings trigger each action of a game. Each action has at most one keyboard or mouse
 * binding and one gamepad binding that the player chooses; actions that cannot be rebound keep
 * their defaults.
 *
 * @param <A> the game's actions
 */
@Log4j2
public class ControlBindings<A extends Enum<A> & ControlAction> {
  private static final String KEY_PREFIX = "Control.";
  private static final String SEPARATOR = ",";

  private final Class<A> actions;
  private final Map<A, List<Binding>> bindings;

  /** Creates the bindings of these actions, at their defaults. */
  public ControlBindings(final Class<A> actions) {
    this.actions = actions;
    this.bindings = new EnumMap<>(actions);
    resetToDefaults();
  }

  /** The bindings of an action, keyboard and mouse first. */
  public List<Binding> getBindings(final A action) {
    return List.copyOf(bindings.get(action));
  }

  /** The action of this group this binding triggers among the ones the player can rebind. */
  public Optional<A> boundTo(final Binding binding, final String group) {
    return Arrays.stream(actions.getEnumConstants()).filter(ControlAction::isRebindable)
        .filter(action -> action.getGroup().equals(group))
        .filter(action -> bindings.get(action).contains(binding)).findFirst();
  }

  /**
   * Makes this binding trigger the action, in place of the action's binding of the same kind
   * (keyboard and mouse, or gamepad). Another action of its group that had it takes the replaced
   * one instead.
   */
  public void rebind(final A action, final Binding binding) {
    final Optional<Binding> replaced = bindings.get(action).stream()
        .filter(old -> old.isGamepad() == binding.isGamepad()).findFirst();
    boundTo(binding, action.getGroup()).filter(other -> other != action).ifPresent(other -> {
      final List<Binding> theirs = bindings.get(other);
      final int position = theirs.indexOf(binding);
      replaced.ifPresentOrElse(old -> theirs.set(position, old), () -> theirs.remove(position));
    });
    final List<Binding> mine = bindings.get(action);
    replaced.ifPresentOrElse(old -> mine.set(mine.indexOf(old), binding), () -> mine.add(binding));
    mine.sort((first, second) -> Boolean.compare(first.isGamepad(), second.isGamepad()));
  }

  /** Puts every action back to its default bindings. */
  public final void resetToDefaults() {
    Arrays.stream(actions.getEnumConstants()).forEach(this::reset);
  }

  /** Puts the actions of one group back to their default bindings. */
  public void resetToDefaults(final String group) {
    Arrays.stream(actions.getEnumConstants()).filter(action -> action.getGroup().equals(group))
        .forEach(this::reset);
  }

  private void reset(final A action) {
    bindings.put(action, new ArrayList<>(action.getDefaults()));
  }

  /** Reads the player's bindings from the settings; unreadable ones keep their defaults. */
  public void load(final AppSettings settings) {
    for (final A action : actions.getEnumConstants()) {
      final String saved = settings.getString(KEY_PREFIX + action.name());
      if (action.isRebindable() && saved != null) {
        try {
          bindings.put(action, Arrays.stream(saved.split(SEPARATOR)).filter(code -> !code.isBlank())
              .map(Binding::parse).collect(Collectors.toCollection(ArrayList::new)));
        } catch (IllegalArgumentException e) {
          log.warn("Keeping the default bindings of {}: {}", action, e.getMessage());
        }
      }
    }
  }

  /** Writes the bindings into the settings. */
  public void save(final AppSettings settings) {
    for (final A action : actions.getEnumConstants()) {
      settings.putString(KEY_PREFIX + action.name(), bindings.get(action).stream()
          .map(Binding::code).collect(Collectors.joining(SEPARATOR)));
    }
  }

  /** The action's bindings as the player reads them, such as "W  /  Left stick up". */
  public String describe(final A action, final IntFunction<String> keyNames) {
    return bindings.get(action).stream().map(binding -> binding.label(keyNames))
        .collect(Collectors.joining("  /  "));
  }
}
