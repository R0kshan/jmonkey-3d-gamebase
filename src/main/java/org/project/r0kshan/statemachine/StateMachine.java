package org.project.r0kshan.statemachine;

/**
 * Runs one state at a time, each frame, switching to the state it returns: leaving the old state
 * and entering the new one. Any game's phases fit: climbing, swimming, an enemy's behaviour.
 *
 * @param <S> the states of the machine
 */
public final class StateMachine<S extends State<S>> {
  private S current;

  /** Starts in this state without entering it: it is taken as already set up. */
  public StateMachine(final S initial) {
    this.current = initial;
  }

  /** The state the machine is in. */
  public S getCurrent() {
    return current;
  }

  /** Runs the current state for a frame, then switches to the state it returns. */
  public void update(final float tpf) {
    switchTo(current.update(tpf));
  }

  /** Leaves the current state and enters this one; nothing happens if it is the current one. */
  public void switchTo(final S next) {
    if (!next.equals(current)) {
      current.exit();
      current = next;
      next.enter();
    }
  }
}
