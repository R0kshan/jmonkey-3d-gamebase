package org.project.r0kshan.example;

import java.util.List;
import junit.framework.TestCase;
import org.project.r0kshan.player.PlayerControl;

public class GameActionTest extends TestCase {
  public void testEveryPlayerControlHasAnAction() {
    for (final PlayerControl control : PlayerControl.values()) {
      assertNotNull(control.name(), GameAction.forPlayer(control));
    }
  }

  public void testThePlayerJumpsWithJump() {
    assertEquals(GameAction.JUMP, GameAction.forPlayer(PlayerControl.JUMP));
  }

  public void testLookAndMenuActionsCanBeRebound() {
    for (final GameAction action : List.of(GameAction.LOOK_UP, GameAction.MENU_UP,
        GameAction.MENU_BACK)) {
      assertTrue(action.name(), action.isRebindable());
    }
  }

  public void testPauseAndMenuClicksAreFixed() {
    for (final GameAction action : List.of(GameAction.PAUSE, GameAction.MENU_CLICK,
        GameAction.MENU_CLICK_BACK)) {
      assertFalse(action.name(), action.isRebindable());
    }
  }
}
