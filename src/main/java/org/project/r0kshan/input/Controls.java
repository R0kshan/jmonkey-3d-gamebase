package org.project.r0kshan.input;

import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.input.KeyInput;
import com.jme3.input.RawInputListener;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.DoubleSupplier;

/**
 * Turns keys, mouse buttons and gamepads into a game's actions, once a frame: whether each action
 * is held, how far (for sticks), and listeners told when it is pressed. Listeners run during the
 * frame's update, never inside input handling, so they may change anything.
 *
 * @param <A> the game's actions
 */
public class Controls<A extends Enum<A> & ControlAction> extends BaseAppState {
  /** How far a stick or trigger must go to count as pressed. */
  public static final float PRESS_REACH = 0.5f;
  private static final float DEFAULT_DEAD_ZONE = 0.15f;

  private final Class<A> actions;
  private final ControlBindings<A> bindings;
  private final Gamepads gamepads;
  private final RawButtons buttons = new RawButtons();
  private final Map<A, List<Runnable>> listeners;
  private final Set<A> held;
  private List<GamepadState> pads = List.of();
  private Optional<Capture> waiting = Optional.empty();
  private DoubleSupplier deadZone = () -> DEFAULT_DEAD_ZONE;

  /** One waiting rebinding: the next press goes to the binder, Escape cancels. */
  private record Capture(Consumer<Binding> bound, Runnable cancelled) {
  }

  /** Creates the controls of these bindings, reading gamepads from this source. */
  public Controls(final ControlBindings<A> bindings, final Class<A> actions,
      final Gamepads gamepads) {
    super();
    this.actions = actions;
    this.bindings = bindings;
    this.gamepads = gamepads;
    this.listeners = new EnumMap<>(actions);
    this.held = EnumSet.noneOf(actions);
  }

  /** Where key and mouse button events go: the app's input, or a replay or a test. */
  public RawInputListener getRawInput() {
    return buttons;
  }

  /** The bindings in use, to show or change them. */
  public ControlBindings<A> getBindings() {
    return bindings;
  }

  /**
   * Reads the stick dead zone from here each frame, from 0 to under 1: how far a stick moves before
   * it counts, so that worn sticks do not drift.
   */
  public void setDeadZone(final DoubleSupplier deadZone) {
    this.deadZone = deadZone;
  }

  /** Runs this each time the action is pressed, until the subscription is cancelled. */
  public Subscription onPress(final A action, final Runnable listener) {
    final Runnable registered = listener::run;
    listeners.computeIfAbsent(action, any -> new ArrayList<>()).add(registered);
    return () -> listeners.get(action).remove(registered);
  }

  /** Whether the action is held this frame; never while the controls are disabled. */
  public boolean isHeld(final A action) {
    return isEnabled() && held.contains(action);
  }

  /**
   * How far the action is pushed this frame, from 0 to 1: a key is all or nothing. Nothing while
   * the controls are disabled.
   */
  public float value(final A action) {
    float value = 0f;
    for (final Binding binding : isEnabled() ? bindings.getBindings(action) : List.<Binding>of()) {
      value = Math.max(value, GamepadReadings.reach(binding, buttons, pads));
    }
    final float ignored = (float) deadZone.getAsDouble();
    return value <= ignored ? 0f : (value - ignored) / (1f - ignored);
  }

  /**
   * Hands the next key, mouse button, gamepad button or stick push to the binder instead of the
   * actions; Escape cancels. Nothing triggers actions meanwhile.
   */
  public void capture(final Consumer<Binding> bound, final Runnable cancelled) {
    waiting = Optional.of(new Capture(bound, cancelled));
  }

  @Override
  protected void initialize(final Application app) {
    app.getInputManager().addRawInputListener(buttons);
  }

  @Override
  protected void cleanup(final Application app) {
    app.getInputManager().removeRawInputListener(buttons);
  }

  @Override
  protected void onEnable() {
    // Input is read in update, while enabled
  }

  @Override
  protected void onDisable() {
    held.clear();
  }

  @Override
  public void update(final float tpf) {
    final List<GamepadState> lastPads = pads;
    pads = gamepads.poll();
    final List<Binding> pressed = new ArrayList<>(buttons.collectPresses());
    pressed.addAll(GamepadReadings.presses(buttons, pads, lastPads));
    final Optional<Capture> capture = waiting;
    if (capture.isEmpty()) {
      trigger(pressed);
    } else if (!pressed.isEmpty()) {
      waiting = Optional.empty();
      final Binding first = pressed.get(0);
      if (first.equals(new Binding.Key(KeyInput.KEY_ESCAPE))) {
        capture.get().cancelled().run();
      } else {
        capture.get().bound().accept(first);
      }
    }
  }

  private void trigger(final List<Binding> pressed) {
    held.clear();
    final List<A> justPressed = new ArrayList<>();
    for (final A action : actions.getEnumConstants()) {
      final List<Binding> mine = bindings.getBindings(action);
      if (mine.stream()
          .anyMatch(binding -> GamepadReadings.reach(binding, buttons, pads) >= PRESS_REACH)) {
        held.add(action);
      }
      if (mine.stream().anyMatch(pressed::contains)) {
        justPressed.add(action);
      }
    }
    justPressed.forEach(action -> listenersOf(action).forEach(Runnable::run));
  }

  /** A copy of the action's listeners, as a listener may subscribe or cancel while they run. */
  private List<Runnable> listenersOf(final A action) {
    return List.copyOf(listeners.getOrDefault(action, List.of()));
  }
}
