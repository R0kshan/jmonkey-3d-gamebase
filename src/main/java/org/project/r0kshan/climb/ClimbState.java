package org.project.r0kshan.climb;

import org.project.r0kshan.statemachine.State;

/** One climbing state: what the character does each frame, and when the jump key is pressed. */
interface ClimbState extends State<ClimbState> {
  /** The phase the animations show. */
  ClimbPhase getPhase();

  /** What the jump key does in this state; nothing unless the state says otherwise. */
  default ClimbState jump() {
    return this;
  }
}
