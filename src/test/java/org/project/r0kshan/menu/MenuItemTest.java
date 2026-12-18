package org.project.r0kshan.menu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

public class MenuItemTest {
  private final AtomicInteger selected = new AtomicInteger();
  private final MenuChoice choice = new MenuChoice("Shadows", List.of("Off", "Low", "High"),
      selected::get, selected::set);
  private final AtomicInteger runs = new AtomicInteger();

  @Test
  public void testLeftClickPicksTheNextChoice() {
    choice.press(true);
    assertEquals("<  Low  >", choice.value());
  }

  @Test
  public void testRightClickWrapsToTheLastChoice() {
    choice.press(false);
    assertEquals(2, selected.get());
  }

  @Test
  public void testLeftClickWrapsToTheFirstChoice() {
    selected.set(2);
    choice.press(true);
    assertEquals(0, selected.get());
  }

  @Test
  public void testButtonRunsOnLeftClick() {
    MenuButton.always("Go", runs::incrementAndGet).press(true);
    assertEquals(1, runs.get());
  }

  @Test
  public void testButtonIgnoresRightClick() {
    MenuButton.always("Go", runs::incrementAndGet).press(false);
    assertEquals(0, runs.get());
  }

  @Test
  public void testDisabledButtonDoesNothing() {
    final MenuButton button = MenuButton.when("Load game", () -> false, runs::incrementAndGet);
    button.press(true);
    assertFalse(button.isEnabled() || runs.get() > 0);
  }

  @Test
  public void testButtonHasNoValue() {
    assertEquals("", MenuButton.always("Go", runs::incrementAndGet).value());
  }
}
