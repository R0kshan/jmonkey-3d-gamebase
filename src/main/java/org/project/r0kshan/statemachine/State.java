package org.project.r0kshan.statemachine;

/**
 * One state of a {@link StateMachine}: what it does each frame, and which state follows it.
 *
 * @param <S> the states of the machine
 */
@FunctionalInterface
public interface State<S extends State<S>> {
  /** Runs this state for a frame; returns itself to stay, or the state to switch to. */
  S update(float tpf);

  /** Called when the machine switches to this state. */
  default void enter() {
    // Most states need nothing set up
  }

  /** Called when the machine switches away from this state. */
  default void exit() {
    // Most states leave nothing to undo
  }
}
