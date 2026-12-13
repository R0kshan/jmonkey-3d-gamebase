package org.project.r0kshan.example;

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
}
