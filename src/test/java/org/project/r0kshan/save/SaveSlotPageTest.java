package org.project.r0kshan.save;

import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.IntStream;
import junit.framework.TestCase;
import org.project.r0kshan.menu.MenuItem;
import org.project.r0kshan.menu.MenuPage;

/** The load page lists slots of any kind of game: here a game is its score. */
public class SaveSlotPageTest extends TestCase {
  private final AtomicReference<SaveSlot<Integer>> picked = new AtomicReference<>();
  private final AtomicInteger backs = new AtomicInteger();

  private static SaveSlot<Integer> slot(final int number) {
    return new SaveSlot<>(number, Instant.parse("2026-12-09T13:05:00Z"), number * 10);
  }

  private MenuPage page(final List<SaveSlot<Integer>> slots) {
    return SaveSlotPage.listing("Load game", slots, score -> score + " points", ZoneOffset.UTC,
        picked::set, backs::incrementAndGet);
  }

  public void testOneButtonPerSlotInOrderThenBack() {
    assertEquals(List.of("Save 2", "Save 1", "Back"), page(List.of(slot(2), slot(1))).items()
        .stream().map(MenuItem::label).toList());
  }

  public void testEachButtonShowsProgressAndWhen() {
    assertEquals("20 points   9 Dec 13:05",
        page(List.of(slot(2))).items().get(0).value());
  }

  public void testPressingAButtonPicksItsSlot() {
    page(List.of(slot(3), slot(1))).items().get(1).press(true);
    assertEquals(slot(1), picked.get());
  }

  public void testBackGoesBack() {
    page(List.of(slot(1))).items().get(1).press(true);
    assertEquals(1, backs.get());
  }

  public void testEscapeGoesBack() {
    page(List.of()).onEscape().run();
    assertEquals(1, backs.get());
  }

  public void testOnlyTheFirstSlotsThatFitAreShown() {
    final List<SaveSlot<Integer>> many = IntStream.rangeClosed(1, 12)
        .mapToObj(SaveSlotPageTest::slot).toList();
    assertEquals(SaveSlotPage.MAX_SLOTS + 1, page(many).items().size());
  }
}
