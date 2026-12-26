package org.project.r0kshan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.jme3.input.KeyInput;
import com.jme3.input.event.KeyInputEvent;
import java.io.IOException;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.project.r0kshan.audio.Music;
import org.project.r0kshan.audio.SoundState;
import org.project.r0kshan.menu.MenuItem;
import org.project.r0kshan.menu.MenuPage;
import org.project.r0kshan.menu.MenuScreen;
import org.project.r0kshan.save.SaveGame;
import org.project.r0kshan.save.SaveSlots;
import org.project.r0kshan.save.TempSaves;
import org.project.r0kshan.settings.Setting;

/** The menu buttons that start, pause, save, leave and load a game, pressed in a running app. */
public class GameFlowPlayTest {
  private static final float STANDING_STILL = 0.01f;
  private static final int SETTLE_FRAMES = 5;
  private static final SaveGame SAVED = new SaveGame(4f, 0f, 1f, 0f, -1f, Set.of(), 7L);

  private Headless<Headless.EmptyApp> game;
  private TempSaves temp;
  private SaveSlots<SaveGame> saves;
  private MenuScreen menu;
  private SoundState sounds;
  private GameFlow flow;

  @BeforeEach
  protected void setUp() throws IOException {
    temp = new TempSaves();
    saves = temp.slots();
    game = Headless.launch();
    menu = new MenuScreen();
    flow = new GameFlow(game.app(), Setting.defaults(), saves, menu, game.app().controls());
    sounds = new SoundState(Setting.defaults());
    game.run(() -> {
      game.app().getStateManager().attach(sounds);
      game.app().getStateManager().attach(menu);
      flow.start();
    });
    game.frames(2);
  }

  @AfterEach
  protected void tearDown() throws IOException {
    game.close();
    temp.delete();
  }

  private void press(final MenuPage page, final String label) {
    final MenuItem item = page.items().stream().filter(row -> row.label().equals(label))
        .findFirst().orElseThrow();
    game.run(() -> item.press(true));
    game.frames(SETTLE_FRAMES);
  }

  private void pressEscape() {
    game.run(flow::escape);
    game.frames(2);
  }

  private GameSession session() {
    return game.app().getStateManager().getState(GameSession.class);
  }

  private boolean isPlaying() {
    return game.call(() -> session() != null);
  }

  private void load(final int slot) {
    press(flow.mainPage(), "Load game");
    press(game.call(menu::getPage), "Save " + slot);
    press(game.call(menu::getPage), "Load");
  }

  private void startAndPause() {
    press(flow.mainPage(), "Start new game");
    pressEscape();
  }

  @Test
  public void testStartNewGameHidesTheMenu() {
    press(flow.mainPage(), "Start new game");
    assertTrue(isPlaying() && !game.call(menu::isEnabled));
  }

  private void tap(final int keyCode) {
    game.run(() -> {
      game.app().controls().getRawInput()
          .onKeyEvent(new KeyInputEvent(keyCode, ' ', true, false));
      game.app().controls().getRawInput()
          .onKeyEvent(new KeyInputEvent(keyCode, ' ', false, false));
    });
    game.frames(SETTLE_FRAMES);
  }

  @Test
  public void testArrowAndEnterStartANewGame() {
    tap(KeyInput.KEY_DOWN);
    tap(KeyInput.KEY_RETURN);
    assertTrue(isPlaying() && !game.call(menu::isEnabled));
  }

  @Test
  public void testEscapeKeyPausesTheGame() {
    press(flow.mainPage(), "Start new game");
    tap(KeyInput.KEY_ESCAPE);
    assertFalse(game.call(() -> session().isEnabled()));
  }

  @Test
  public void testEscapeKeyInThePauseMenuResumes() {
    press(flow.mainPage(), "Start new game");
    tap(KeyInput.KEY_ESCAPE);
    tap(KeyInput.KEY_ESCAPE);
    assertTrue(game.call(() -> session().isEnabled()));
  }

  @Test
  public void testEscapeKeyDoesNotQuit() {
    tap(KeyInput.KEY_ESCAPE);
    assertTrue(game.call(menu::isEnabled));
  }

  @Test
  public void testMenuPlaysTheChiptune() {
    assertEquals(Music.MENU, game.call(sounds::getTrack));
  }

  @Test
  public void testStartingAGameSwitchesToTheGameMusic() {
    press(flow.mainPage(), "Start new game");
    assertEquals(Music.GAME, game.call(sounds::getTrack));
  }

  @Test
  public void testPausingKeepsTheGameMusic() {
    startAndPause();
    assertEquals(Music.GAME, game.call(sounds::getTrack));
  }

  @Test
  public void testMainMenuBringsTheChiptuneBack() {
    startAndPause();
    press(flow.pausePage(), "Main menu");
    assertEquals(Music.MENU, game.call(sounds::getTrack));
  }

  @Test
  public void testLoadingAGameSwitchesToTheGameMusic() throws IOException {
    saves.saveNew(SAVED);
    load(1);
    assertEquals(Music.GAME, game.call(sounds::getTrack));
  }

  @Test
  public void testEscapePausesTheGame() {
    startAndPause();
    assertFalse(game.call(() -> session().isEnabled() || !menu.isEnabled()));
  }

  @Test
  public void testEscapeInThePauseMenuResumes() {
    startAndPause();
    pressEscape();
    assertTrue(game.call(() -> session().isEnabled() && !menu.isEnabled()));
  }

  @Test
  public void testSaveGameWritesTheGameAsItStands() {
    startAndPause();
    press(flow.pausePage(), "Save game");
    assertEquals(game.call(() -> session().snapshot()), saves.load(1).orElseThrow().game());
  }

  @Test
  public void testSaveGameSaysItSaved() {
    startAndPause();
    final MenuPage pause = flow.pausePage();
    press(pause, "Save game");
    assertEquals("Game saved", pause.items().get(1).label());
  }

  @Test
  public void testMainMenuEndsTheGame() {
    startAndPause();
    press(flow.pausePage(), "Main menu");
    assertFalse(isPlaying());
  }

  @Test
  public void testLoadGameResumesTheSave() throws IOException {
    saves.saveNew(SAVED);
    load(1);
    assertTrue(SAVED.feet().distance(game.call(() -> session().snapshot()).feet()) < 0.05f);
  }

  @Test
  public void testSaveThenLoadComesBackToTheSameGame() {
    startAndPause();
    press(flow.pausePage(), "Save game");
    final SaveGame saved = saves.load(1).orElseThrow().game();
    press(flow.pausePage(), "Main menu");
    load(1);
    assertSameGame(saved, game.call(() -> session().snapshot()));
  }

  private static void assertSameGame(final SaveGame expected, final SaveGame actual) {
    assertEquals(expected.world(), actual.world());
    assertEquals(expected.collected(), actual.collected());
    assertEquals(expected.facing(), actual.facing());
    assertTrue(expected.feet().distance(actual.feet()) < STANDING_STILL, actual.toString());
  }
}
