package org.project.r0kshan.example;

import org.project.r0kshan.input.ControlBindings;
import org.project.r0kshan.input.Controls;
import org.project.r0kshan.input.Gamepads;

/** The controls of this game, so that its states can find them by class. */
public class GameControls extends Controls<GameAction> {
  /** Creates the controls with these bindings, reading gamepads from this source. */
  public GameControls(final ControlBindings<GameAction> bindings, final Gamepads gamepads) {
    super(bindings, GameAction.class, gamepads);
  }
}
