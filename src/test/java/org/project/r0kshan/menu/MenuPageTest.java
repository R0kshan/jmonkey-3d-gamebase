package org.project.r0kshan.menu;

import java.util.List;
import junit.framework.TestCase;

public class MenuPageTest extends TestCase {
  private static final MenuPage PAGE = new MenuPage("Main", List.of(
      MenuButton.always("New", () -> { }),
      MenuButton.when("Load", () -> false, () -> { }),
      MenuButton.always("Settings", () -> { }),
      MenuButton.always("Quit", () -> { })), () -> { });

  public void testDownFromNothingGoesToTheFirstRow() {
    assertEquals(0, PAGE.nextEnabled(-1, 1));
  }

  public void testUpFromNothingGoesToTheLastRow() {
    assertEquals(3, PAGE.nextEnabled(-1, -1));
  }

  public void testDownSkipsDisabledRows() {
    assertEquals(2, PAGE.nextEnabled(0, 1));
  }

  public void testUpSkipsDisabledRows() {
    assertEquals(0, PAGE.nextEnabled(2, -1));
  }

  public void testDownWrapsToTheTop() {
    assertEquals(0, PAGE.nextEnabled(3, 1));
  }

  public void testUpWrapsToTheBottom() {
    assertEquals(3, PAGE.nextEnabled(0, -1));
  }

  public void testNoOtherEnabledRowStaysPut() {
    final MenuPage single = new MenuPage("One", List.of(MenuButton.always("Only", () -> { }),
        MenuButton.when("Off", () -> false, () -> { })), () -> { });
    assertEquals(0, single.nextEnabled(0, 1));
  }

  public void testSnapshotChangesWithWhatTheRowsShow() {
    final int[] state = {0};
    final MenuPage page = new MenuPage("Saving", List.of(new MenuButton(
        () -> state[0] == 0 ? "Save game" : "Game saved", () -> "", () -> true, () -> { })),
        () -> { });
    assertEquals(List.of("Save game\t\ttrue"), page.snapshot());
    state[0] = 1;
    assertEquals(List.of("Game saved\t\ttrue"), page.snapshot());
  }
}
