package org.project.r0kshan.input;

import com.jme3.input.RawInputListenerAdapter;
import com.jme3.input.event.KeyInputEvent;
import com.jme3.input.event.MouseButtonEvent;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** The keys and mouse buttons held down, and every press since they were last collected. */
public class RawButtons extends RawInputListenerAdapter {
  private final Set<Binding> down = new HashSet<>();
  private final List<Binding> presses = new ArrayList<>();

  /** Creates the recorder, empty until the app's input reaches it. */
  public RawButtons() {
    super();
    // Filled by input events
  }

  @Override
  public void onKeyEvent(final KeyInputEvent event) {
    if (!event.isRepeating()) {
      record(new Binding.Key(event.getKeyCode()), event.isPressed());
    }
  }

  @Override
  public void onMouseButtonEvent(final MouseButtonEvent event) {
    record(new Binding.Mouse(event.getButtonIndex()), event.isPressed());
  }

  private void record(final Binding binding, final boolean pressed) {
    if (pressed) {
      down.add(binding);
      presses.add(binding);
    } else {
      down.remove(binding);
    }
  }

  /** Whether this key or mouse button is held now. */
  public boolean isDown(final Binding binding) {
    return down.contains(binding);
  }

  /** The keys and mouse buttons pressed since the last call, in order. */
  public List<Binding> collectPresses() {
    final List<Binding> collected = List.copyOf(presses);
    presses.clear();
    return collected;
  }
}
