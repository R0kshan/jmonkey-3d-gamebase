package org.project.r0kshan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.jme3.math.Vector3f;
import java.io.IOException;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.project.r0kshan.interactables.InteractableKind;
import org.project.r0kshan.interactables.InteractableLayout;
import org.project.r0kshan.interactables.InteractableType;
import org.project.r0kshan.interactables.Placement;
import org.project.r0kshan.menu.MenuItem;
import org.project.r0kshan.menu.MenuPage;
import org.project.r0kshan.menu.MenuScreen;
import org.project.r0kshan.save.SaveGame;
import org.project.r0kshan.save.SaveSlot;
import org.project.r0kshan.save.SaveSlots;
import org.project.r0kshan.save.TempSaves;
import org.project.r0kshan.settings.Setting;

/**
 * Three different saved games, each picked from the Load game list in a running app: each loads
 * its own position, facing and collected items, and progress made after loading is saved back
 * into its own slot only.
 */
public class MultipleSavesTest {
  private static final int SETTLE_FRAMES = 5;
  private static final float CLOSE = 0.05f;
  private static final List<Placement> LAYOUT = InteractableLayout.testArea();
  private static final List<Integer> COLLECTIBLES = IntStream.range(0, LAYOUT.size())
      .filter(index -> LAYOUT.get(index).type().getKind() == InteractableKind.COLLECTIBLE)
      .boxed().toList();
  /** The gem lying alone on the ground, which a player standing on it picks up. */
  private static final int GROUND_GEM = IntStream.range(0, LAYOUT.size())
      .filter(index -> LAYOUT.get(index).type() == InteractableType.GEM
          && LAYOUT.get(index).baseHeight() < 1f)
      .findFirst().orElseThrow();
  private static final List<SaveGame> GAMES = List.of(
      new SaveGame(-6f, 0f, 2f, 1f, 0f, Set.of(COLLECTIBLES.get(0)), 7L),
      new SaveGame(10f, 0f, 10f, 0f, -1f, Set.of(COLLECTIBLES.get(1), COLLECTIBLES.get(2)),
          8L),
      new SaveGame(-3f, 0f, -12f, -1f, 0f, Set.of(), 9L));

  private Headless<Headless.EmptyApp> game;
  private TempSaves temp;
  private SaveSlots<SaveGame> saves;
  private MenuScreen menu;
  private GameFlow flow;

  @BeforeEach
  protected void setUp() throws IOException {
    temp = new TempSaves();
    saves = temp.slots();
    for (final SaveGame saved : GAMES) {
      saves.saveNew(saved);
    }
    game = Headless.launch();
    menu = new MenuScreen();
    flow = new GameFlow(game.app(), Setting.defaults(), saves, menu, game.app().controls());
    game.run(() -> {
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

  private MenuPage loadPage() {
    press(flow.mainPage(), "Load game");
    return game.call(menu::getPage);
  }

  private void load(final int slot) {
    press(loadPage(), "Save " + slot);
    press(game.call(menu::getPage), "Load");
  }

  private void delete(final int slot) {
    press(loadPage(), "Save " + slot);
    press(game.call(menu::getPage), "Delete");
    press(game.call(menu::getPage), "Delete");
  }

  private List<String> shownLabels() {
    return game.call(menu::getPage).items().stream().map(MenuItem::label).toList();
  }

  private SaveGame playing() {
    return game.call(() -> game.app().getStateManager().getState(GameSession.class).snapshot());
  }

  private void pauseSaveAndLeave() {
    game.run(flow::escape);
    game.frames(2);
    press(flow.pausePage(), "Save game");
    press(flow.pausePage(), "Main menu");
  }

  private SaveGame slot(final int number) {
    return saves.load(number).orElseThrow().game();
  }

  private static SaveGame standingOnTheGroundGem(final SaveGame saved) {
    final Placement gem = LAYOUT.get(GROUND_GEM);
    return new SaveGame(gem.positionX(), 0f, gem.positionZ(), saved.facingX(), saved.facingZ(),
        saved.collected(), saved.world());
  }

  @Test
  public void testLoadListShowsEverySaveNewestFirst() {
    assertEquals(List.of("Save 3", "Save 2", "Save 1", "Back"),
        loadPage().items().stream().map(MenuItem::label).toList());
  }

  @Test
  public void testLoadListShowsEachSavesProgress() {
    final int total = COLLECTIBLES.size();
    assertEquals(List.of("0 / " + total, "2 / " + total, "1 / " + total),
        loadPage().items().stream().limit(GAMES.size())
            .map(item -> item.value().substring(0, item.value().indexOf(" collected")))
            .toList());
  }

  @Test
  public void testListCountsOnlyRealCollectibles() throws IOException {
    final int notCollectible = IntStream.range(0, LAYOUT.size())
        .filter(index -> !COLLECTIBLES.contains(index)).findFirst().orElseThrow();
    saves.saveNew(new SaveGame(0f, 0f, 0f, 0f, 1f,
        Set.of(COLLECTIBLES.get(0), notCollectible, 9999), 7L));
    final String detail = loadPage().items().get(0).value();
    assertEquals("1 / " + COLLECTIBLES.size(), detail.substring(0, detail.indexOf(" collected")));
  }

  @Test
  public void testEachSaveLoadsItsOwnPosition() {
    for (int slot = 1; slot <= GAMES.size(); slot++) {
      load(slot);
      final Vector3f feet = playing().feet();
      assertTrue(GAMES.get(slot - 1).feet().distance(feet) < CLOSE, "save " + slot + " at " + feet);
      pauseSaveAndLeave();
    }
  }

  @Test
  public void testEachSaveLoadsItsOwnFacing() {
    for (int slot = 1; slot <= GAMES.size(); slot++) {
      load(slot);
      final Vector3f facing = playing().facing();
      assertTrue(GAMES.get(slot - 1).facing().distance(facing) < CLOSE,
          "save " + slot + " facing " + facing);
      pauseSaveAndLeave();
    }
  }

  @Test
  public void testEachSaveLoadsItsOwnCollectedItems() {
    for (int slot = 1; slot <= GAMES.size(); slot++) {
      load(slot);
      assertEquals(GAMES.get(slot - 1).collected(), playing().collected(), "save " + slot);
      pauseSaveAndLeave();
    }
  }

  @Test
  public void testProgressAfterLoadingIsPlayed() throws IOException {
    saves.save(2, standingOnTheGroundGem(GAMES.get(1)));
    load(2);
    assertTrue(playing().collected().contains(GROUND_GEM));
  }

  @Test
  public void testProgressIsSavedIntoTheLoadedSlot() throws IOException {
    saves.save(2, standingOnTheGroundGem(GAMES.get(1)));
    load(2);
    pauseSaveAndLeave();
    assertEquals(GAMES.get(1).collected().size() + 1, slot(2).collected().size());
  }

  @Test
  public void testProgressLeavesTheOtherSlotsAlone() throws IOException {
    saves.save(2, standingOnTheGroundGem(GAMES.get(1)));
    load(2);
    pauseSaveAndLeave();
    assertEquals(List.of(GAMES.get(0), GAMES.get(2)), List.of(slot(1), slot(3)));
  }

  @Test
  public void testSavedProgressLoadsBackNextTime() throws IOException {
    saves.save(2, standingOnTheGroundGem(GAMES.get(1)));
    load(2);
    pauseSaveAndLeave();
    load(2);
    assertEquals(slot(2).collected(), playing().collected());
  }

  @Test
  public void testSavedProgressShowsInTheList() throws IOException {
    saves.save(2, standingOnTheGroundGem(GAMES.get(1)));
    load(2);
    pauseSaveAndLeave();
    final MenuItem first = loadPage().items().get(0);
    assertEquals("Save 2 3 / " + COLLECTIBLES.size(),
        first.label() + " " + first.value().substring(0, first.value().indexOf(" collected")));
  }

  @Test
  public void testSavingALoadedGameAddsNoSlot() {
    load(1);
    pauseSaveAndLeave();
    assertEquals(GAMES.size(), saves.list().size());
  }

  @Test
  public void testNewGameSavesIntoANewSlot() {
    press(flow.mainPage(), "Start new game");
    pauseSaveAndLeave();
    assertEquals(GAMES.size() + 1, saves.list().get(0).number());
  }

  @Test
  public void testNewGameLeavesTheOldSlotsAlone() {
    press(flow.mainPage(), "Start new game");
    pauseSaveAndLeave();
    assertEquals(GAMES, List.of(slot(1), slot(2), slot(3)));
  }

  @Test
  public void testSavingANewGameTwiceKeepsOneSlot() {
    press(flow.mainPage(), "Start new game");
    game.run(flow::escape);
    game.frames(2);
    final MenuItem save = flow.pausePage().items().get(1);
    game.run(() -> save.press(true));
    game.run(() -> save.press(true));
    assertEquals(GAMES.size() + 1, saves.list().size());
  }

  @Test
  public void testDeletedSaveLeavesTheList() {
    delete(2);
    assertEquals(List.of("Save 3", "Save 1", "Back"), shownLabels());
  }

  @Test
  public void testDeletedSaveIsGoneFromDisk() {
    delete(2);
    assertTrue(saves.load(2).isEmpty());
  }

  @Test
  public void testDeletingLeavesTheOtherSavesLoadable() {
    delete(2);
    for (final int slot : new int[] {1, 3}) {
      load(slot);
      assertEquals(GAMES.get(slot - 1).collected(), playing().collected(), "save " + slot);
      pauseSaveAndLeave();
    }
  }

  @Test
  public void testCancelKeepsTheSave() {
    press(loadPage(), "Save 2");
    press(game.call(menu::getPage), "Delete");
    press(game.call(menu::getPage), "Cancel");
    assertTrue(saves.load(2).isPresent());
  }

  @Test
  public void testDeletingEverySaveGreysOutLoadGame() {
    for (int slot = 1; slot <= GAMES.size(); slot++) {
      delete(slot);
    }
    assertFalse(game.call(() -> menu.getPage().items().get(1).isEnabled()));
  }

  @Test
  public void testANewGameCanBeSavedAfterDeleting() {
    delete(3);
    press(flow.mainPage(), "Start new game");
    pauseSaveAndLeave();
    assertEquals(GAMES.size(), saves.list().size());
  }

  @Test
  public void testEveryGameKeepsItsOwnSlot() {
    load(1);
    pauseSaveAndLeave();
    load(3);
    pauseSaveAndLeave();
    press(flow.mainPage(), "Start new game");
    pauseSaveAndLeave();
    assertEquals(List.of(4, 3, 1, 2),
        saves.list().stream().map(SaveSlot::number).toList());
  }
}
