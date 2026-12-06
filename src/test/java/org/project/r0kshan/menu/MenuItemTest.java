package org.project.r0kshan.menu;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import junit.framework.TestCase;

public class MenuItemTest extends TestCase {
  private final AtomicInteger selected = new AtomicInteger();
  private final MenuChoice choice = new MenuChoice("Shadows", List.of("Off", "Low", "High"),
      selected::get, selected::set);
  private final AtomicInteger runs = new AtomicInteger();

  public void testLeftClickPicksTheNextChoice() {
    choice.press(true);
    assertEquals("<  Low  >", choice.value());
  }

  public void testRightClickWrapsToTheLastChoice() {
    choice.press(false);
    assertEquals(2, selected.get());
  }

  public void testLeftClickWrapsToTheFirstChoice() {
    selected.set(2);
    choice.press(true);
    assertEquals(0, selected.get());
  }

  public void testButtonRunsOnLeftClick() {
    MenuButton.always("Go", runs::incrementAndGet).press(true);
    assertEquals(1, runs.get());
  }

  public void testButtonIgnoresRightClick() {
    MenuButton.always("Go", runs::incrementAndGet).press(false);
    assertEquals(0, runs.get());
  }

  public void testDisabledButtonDoesNothing() {
    final MenuButton button = MenuButton.when("Load game", () -> false, runs::incrementAndGet);
    button.press(true);
    assertFalse(button.isEnabled() || runs.get() > 0);
  }

  public void testButtonHasNoValue() {
    assertEquals("", MenuButton.always("Go", runs::incrementAndGet).value());
  }
}
