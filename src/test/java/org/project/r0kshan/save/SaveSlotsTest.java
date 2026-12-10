package org.project.r0kshan.save;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Properties;
import java.util.stream.Stream;
import junit.framework.TestCase;

/** Save slots work for any kind of game: here a game is just a line of text. */
public class SaveSlotsTest extends TestCase {
  private static final SaveFormat<String> TEXT = new SaveFormat<>() {
    @Override
    public void write(final String game, final Properties properties) {
      properties.setProperty("text", game);
    }

    @Override
    public String read(final Properties properties) {
      final String text = properties.getProperty("text");
      if (text == null) {
        throw new IllegalArgumentException("no text");
      }
      return text;
    }
  };

  private Path folder;
  private SaveSlots<String> slots;

  @Override
  protected void setUp() throws IOException {
    folder = Files.createTempDirectory("slots").resolve("saves");
    slots = new SaveSlots<>(folder, TEXT, new StepClock());
  }

  @Override
  protected void tearDown() throws IOException {
    try (Stream<Path> paths = Files.walk(folder.getParent())) {
      for (final Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
        Files.delete(path);
      }
    }
  }

  private List<String> games() {
    return slots.list().stream().map(slot -> slot.number() + ":" + slot.game()).toList();
  }

  private void writeRaw(final String name, final String content) throws IOException {
    Files.createDirectories(folder);
    Files.writeString(folder.resolve(name), content, StandardCharsets.UTF_8);
  }

  public void testNoFolderMeansNoSaves() {
    assertTrue(slots.isEmpty());
  }

  public void testFirstSaveIsSlotOne() throws IOException {
    assertEquals(1, slots.saveNew("first").number());
  }

  public void testNewSavesGetTheNextNumbers() throws IOException {
    slots.saveNew("a");
    slots.saveNew("b");
    assertEquals(3, slots.saveNew("c").number());
  }

  public void testListShowsTheNewestFirst() throws IOException {
    slots.saveNew("a");
    slots.saveNew("b");
    slots.saveNew("c");
    assertEquals(List.of("3:c", "2:b", "1:a"), games());
  }

  public void testEachSlotLoadsItsOwnGame() throws IOException {
    slots.saveNew("a");
    slots.saveNew("b");
    assertEquals("a b", slots.load(1).orElseThrow().game() + " "
        + slots.load(2).orElseThrow().game());
  }

  public void testSavingASlotReplacesOnlyThatSlot() throws IOException {
    slots.saveNew("a");
    slots.saveNew("b");
    slots.save(1, "a, later");
    assertEquals(List.of("1:a, later", "2:b"), games());
  }

  public void testSavingASlotMakesItTheNewest() throws IOException {
    final SaveSlot<String> first = slots.saveNew("a");
    slots.saveNew("b");
    assertTrue(slots.save(1, "a again").savedAt().isAfter(first.savedAt()));
  }

  public void testSavedTimeIsKept() throws IOException {
    final SaveSlot<String> saved = slots.saveNew("a");
    assertEquals(saved, slots.load(1).orElseThrow());
  }

  public void testMissingSlotLoadsNothing() {
    assertTrue(slots.load(7).isEmpty());
  }

  public void testNumbersContinueAfterTheHighest() throws IOException {
    slots.save(5, "five");
    assertEquals(6, slots.saveNew("six").number());
  }

  public void testUnreadableSlotIsSkipped() throws IOException {
    slots.saveNew("a");
    writeRaw("slot-2.properties", "garbage without a date");
    assertEquals(List.of("1:a"), games());
  }

  public void testUnreadableSlotIsNeverOverwritten() throws IOException {
    writeRaw("slot-1.properties", "garbage");
    assertEquals(2, slots.saveNew("a").number());
  }

  public void testSlotWithoutItsGameIsSkipped() throws IOException {
    writeRaw("slot-1.properties", "slot.savedAt=2026-12-09T10:00:00Z\n");
    assertTrue(slots.isEmpty());
  }

  public void testOtherFilesAreIgnored() throws IOException {
    writeRaw("notes.txt", "not a save");
    slots.saveNew("a");
    assertEquals(List.of("1:a"), games());
  }

  public void testDeletingRemovesOnlyThatSlot() throws IOException {
    slots.saveNew("a");
    slots.saveNew("b");
    slots.saveNew("c");
    slots.delete(2);
    assertEquals(List.of("3:c", "1:a"), games());
  }

  public void testDeletingSaysWhetherThereWasASlot() throws IOException {
    slots.saveNew("a");
    assertEquals("true false", slots.delete(1) + " " + slots.delete(1));
  }

  public void testDeletingTheOnlySlotLeavesNoSaves() throws IOException {
    slots.saveNew("a");
    slots.delete(1);
    assertTrue(slots.isEmpty());
  }

  public void testNoDraftIsLeftBehind() throws IOException {
    slots.saveNew("a");
    slots.save(1, "b");
    try (Stream<Path> files = Files.list(folder)) {
      assertEquals(List.of("slot-1.properties"),
          files.map(file -> file.getFileName().toString()).toList());
    }
  }
}
