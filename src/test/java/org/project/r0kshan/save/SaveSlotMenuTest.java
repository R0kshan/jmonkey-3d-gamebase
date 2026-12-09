package org.project.r0kshan.save;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.ZoneOffset;
import java.util.Comparator;
import java.util.List;
import java.util.Properties;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import junit.framework.TestCase;
import org.project.r0kshan.menu.MenuButton;
import org.project.r0kshan.menu.MenuItem;
import org.project.r0kshan.menu.MenuPage;
import org.project.r0kshan.menu.MenuScreen;

/** The save menu works for any kind of game: here a game is its score. */
public class SaveSlotMenuTest extends TestCase {
  private static final SaveFormat<Integer> SCORE = new SaveFormat<>() {
    @Override
    public void write(final Integer game, final Properties properties) {
      properties.setProperty("score", game.toString());
    }

    @Override
    public Integer read(final Properties properties) {
      return Integer.valueOf(properties.getProperty("score", ""));
    }
  };
  private static final MenuPage HOME = new MenuPage("Home",
      List.of(MenuButton.always("Play", () -> { })), () -> { });

  private final AtomicReference<SaveSlot<Integer>> loaded = new AtomicReference<>();
  private final MenuScreen menu = new MenuScreen();
  private Path folder;
  private SaveSlots<Integer> slots;
  private SaveSlotMenu<Integer> saveMenu;

  @Override
  protected void setUp() throws IOException {
    folder = Files.createTempDirectory("menu");
    slots = new SaveSlots<>(folder, SCORE, new StepClock());
    saveMenu = new SaveSlotMenu<>(menu, slots, score -> score + " points", ZoneOffset.UTC,
        loaded::set, () -> HOME);
    slots.saveNew(10);
    slots.saveNew(20);
    menu.show(HOME);
    menu.open(saveMenu.listPage());
  }

  @Override
  protected void tearDown() throws IOException {
    try (Stream<Path> paths = Files.walk(folder)) {
      for (final Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
        Files.delete(path);
      }
    }
  }

  private void press(final String label) {
    menu.getPage().items().stream().filter(item -> item.label().equals(label)).findFirst()
        .orElseThrow().press(true);
  }

  private List<String> labels() {
    return menu.getPage().items().stream().map(MenuItem::label).toList();
  }

  public void testListShowsEachSaveNewestFirstThenBack() {
    assertEquals(List.of("Save 2", "Save 1", "Back"), labels());
  }

  public void testEachSaveShowsProgressAndWhen() {
    assertEquals("20 points   9 Dec 10:02", menu.getPage().items().get(0).value());
  }

  public void testListShowsOnlyTheSavesThatFit() throws IOException {
    for (int extra = 0; extra < 10; extra++) {
      slots.saveNew(extra);
    }
    assertEquals(SaveSlotMenu.MAX_SLOTS + 1, saveMenu.listPage().items().size());
  }

  public void testPickingASaveOffersLoadDeleteAndBack() {
    press("Save 1");
    assertEquals(List.of("Load", "Delete", "Back"), labels());
  }

  public void testSavePageIsNamedAfterItsSlot() {
    press("Save 1");
    assertEquals("Save 1", menu.getPage().title());
  }

  public void testLoadLoadsThatSave() {
    press("Save 1");
    press("Load");
    assertEquals(10, (int) loaded.get().game());
  }

  public void testDeleteAsksFirst() {
    press("Save 1");
    press("Delete");
    assertEquals("Delete save 1? Delete, Cancel", menu.getPage().title() + " "
        + String.join(", ", labels()));
  }

  public void testAskingDeletesNothing() {
    press("Save 1");
    press("Delete");
    assertTrue(slots.load(1).isPresent());
  }

  public void testCancelKeepsTheSaveAndGoesBack() {
    press("Save 1");
    press("Delete");
    press("Cancel");
    assertEquals("Save 1 true", menu.getPage().title() + " " + slots.load(1).isPresent());
  }

  public void testEscapeOnTheQuestionKeepsTheSave() {
    press("Save 1");
    press("Delete");
    menu.back();
    assertTrue(slots.load(1).isPresent());
  }

  public void testConfirmingDeletesTheSave() {
    press("Save 1");
    press("Delete");
    press("Delete");
    assertTrue(slots.load(1).isEmpty());
  }

  public void testConfirmingReturnsToTheUpdatedList() {
    press("Save 1");
    press("Delete");
    press("Delete");
    assertEquals(List.of("Save 2", "Back"), labels());
  }

  public void testBackFromTheListAfterDeletingReturnsHome() {
    press("Save 1");
    press("Delete");
    press("Delete");
    press("Back");
    assertSame(HOME, menu.getPage());
  }

  public void testDeletingTheLastSaveReturnsHome() {
    IntStream.of(1, 2).forEach(number -> {
      press("Save " + number);
      press("Delete");
      press("Delete");
    });
    assertSame(HOME, menu.getPage());
  }

  public void testDeletingLoadsNothing() {
    press("Save 1");
    press("Delete");
    press("Delete");
    assertNull(loaded.get());
  }
}
