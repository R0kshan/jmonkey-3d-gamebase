package org.project.r0kshan;

import com.jme3.math.Vector3f;
import java.io.IOException;
import java.util.Set;
import junit.framework.TestCase;
import org.project.r0kshan.input.ControlBindings;
import org.project.r0kshan.input.Gamepads;
import org.project.r0kshan.menu.MenuItem;
import org.project.r0kshan.menu.MenuScreen;
import org.project.r0kshan.save.SaveGame;
import org.project.r0kshan.save.SaveSlots;
import org.project.r0kshan.save.TempSaves;
import org.project.r0kshan.settings.Setting;

public class GameFlowTest extends TestCase {
  private TempSaves temp;
  private SaveSlots<SaveGame> saves;
  private GameFlow flow;

  @Override
  protected void setUp() throws IOException {
    temp = new TempSaves();
    saves = temp.slots();
    flow = new GameFlow(new Gamebase(Setting.defaults()), Setting.defaults(), saves,
        new MenuScreen(),
        new GameControls(new ControlBindings<>(GameAction.class), Gamepads.NONE));
  }

  @Override
  protected void tearDown() throws IOException {
    temp.delete();
  }

  private MenuItem loadGame() {
    return flow.mainPage().items().get(1);
  }

  public void testMainMenuOffersTheFourChoices() {
    assertEquals("Start new game, Load game, Settings, Quit game", String.join(", ",
        flow.mainPage().items().stream().map(MenuItem::label).toList()));
  }

  public void testLoadIsGreyedOutWithoutASave() {
    assertFalse(loadGame().isEnabled());
  }

  public void testLoadIsAvailableOnceSaved() throws IOException {
    saves.saveNew(SaveGame.from(Vector3f.ZERO, Vector3f.UNIT_Z, Set.of()));
    assertTrue(loadGame().isEnabled());
  }

  public void testPauseMenuOffersResumeSaveSettingsMainMenuAndQuit() {
    assertEquals("Resume, Save game, Settings, Main menu, Quit game", String.join(", ",
        flow.pausePage().items().stream().map(MenuItem::label).toList()));
  }
}
