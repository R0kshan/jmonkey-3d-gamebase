package org.project.r0kshan.input;

/** A listener's registration; cancelling it stops the listener for good. */
@FunctionalInterface
public interface Subscription {
  /** Stops the listener. */
  void cancel();
}
