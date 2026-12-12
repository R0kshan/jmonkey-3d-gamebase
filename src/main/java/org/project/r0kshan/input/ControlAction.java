package org.project.r0kshan.input;

import java.util.List;

/** Something the player does, such as jumping, that bindings trigger. Games list theirs. */
public interface ControlAction {
  /** How the action is shown to the player. */
  String getLabel();

  /** The bindings it starts with, and returns to on a reset. */
  List<Binding> getDefaults();

  /** Whether the player may change its bindings. */
  boolean isRebindable();

  /**
   * The actions used together, such as playing or the menus. Actions of different groups are
   * never used at once, so they may share a binding.
   */
  String getGroup();
}
