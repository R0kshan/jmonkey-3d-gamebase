package org.project.r0kshan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.jme3.math.Vector3f;
import java.io.IOException;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.project.r0kshan.input.ControlBindings;
import org.project.r0kshan.input.Gamepads;
import org.project.r0kshan.menu.MenuItem;
import org.project.r0kshan.menu.MenuScreen;
import org.project.r0kshan.save.SaveGame;
import org.project.r0kshan.save.SaveSlots;
import org.project.r0kshan.save.TempSaves;
import org.project.r0kshan.settings.Setting;

public class GameFlowTest {
  private TempSaves temp;
  private SaveSlots<SaveGame> saves;
  private GameFlow flow;

  @BeforeEach
  protected void setUp() throws IOException {
    temp = new TempSaves();
    saves = temp.slots();
    flow = new GameFlow(new Gamebase(Setting.defaults()), Setting.defaults(), saves,
        new MenuScreen(),
        new GameControls(new ControlBindings<>(GameAction.class), Gamepads.NONE));
  }

  @AfterEach
  protected void tearDown() throws IOException {
    temp.delete();
  }

  private MenuItem loadGame() {
    return flow.mainPage().items().get(1);
  }

  @Test
  public void testMainMenuOffersTheFourChoices() {
    assertEquals("Start new game, Load game, Settings, Quit game", String.join(", ",
        flow.mainPage().items().stream().map(MenuItem::label).toList()));
  }

  @Test
  public void testLoadIsGreyedOutWithoutASave() {
    assertFalse(loadGame().isEnabled());
  }

  @Test
  public void testLoadIsAvailableOnceSaved() throws IOException {
    saves.saveNew(SaveGame.from(Vector3f.ZERO, Vector3f.UNIT_Z, Set.of(), 7L));
    assertTrue(loadGame().isEnabled());
  }

  @Test
  public void testPauseMenuOffersResumeSaveSettingsMainMenuAndQuit() {
    assertEquals("Resume, Save game, Settings, Main menu, Quit game", String.join(", ",
        flow.pausePage().items().stream().map(MenuItem::label).toList()));
  }
}
