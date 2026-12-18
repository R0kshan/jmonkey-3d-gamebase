package org.project.r0kshan.menu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.project.r0kshan.Headless;

/** Moving through a page and pressing rows with commands, as the keyboard and gamepad do. */
public class MenuNavigationTest {
  private final List<String> pressed = new ArrayList<>();
  private final AtomicInteger choice = new AtomicInteger();
  private Headless<Headless.EmptyApp> game;
  private MenuScreen menu;

  @BeforeEach
  protected void setUp() {
    game = Headless.launch();
    menu = new MenuScreen();
    final MenuPage page = new MenuPage("Test", List.of(
        MenuButton.always("First", () -> pressed.add("First")),
        MenuButton.when("Off", () -> false, () -> pressed.add("Off")),
        new MenuChoice("Pick", List.of("a", "b", "c"), choice::get, choice::set),
        MenuButton.always("Last", () -> pressed.add("Last"))), () -> pressed.add("Escape"));
    game.run(() -> {
      game.app().getStateManager().attach(menu);
      menu.show(page);
    });
    game.frames(2);
  }

  @AfterEach
  protected void tearDown() {
    game.close();
  }

  private void commands(final MenuCommand... commands) {
    for (final MenuCommand command : commands) {
      game.run(() -> menu.navigate(command));
    }
  }

  @Test
  public void testNothingIsHighlightedAtFirst() {
    assertEquals(-1, (int) game.call(menu::getFocus));
  }

  @Test
  public void testDownHighlightsTheFirstRow() {
    commands(MenuCommand.BELOW);
    assertEquals(0, (int) game.call(menu::getFocus));
  }

  @Test
  public void testDownSkipsTheDisabledRow() {
    commands(MenuCommand.BELOW, MenuCommand.BELOW);
    assertEquals(2, (int) game.call(menu::getFocus));
  }

  @Test
  public void testConfirmPressesTheHighlightedRow() {
    commands(MenuCommand.ABOVE, MenuCommand.CONFIRM);
    assertEquals(List.of("Last"), pressed);
  }

  @Test
  public void testConfirmWithNothingHighlightedDoesNothing() {
    commands(MenuCommand.CONFIRM);
    assertTrue(pressed.isEmpty());
  }

  @Test
  public void testRightPicksTheNextChoice() {
    commands(MenuCommand.BELOW, MenuCommand.BELOW, MenuCommand.NEXT);
    assertEquals(1, choice.get());
  }

  @Test
  public void testLeftPicksThePreviousChoice() {
    commands(MenuCommand.BELOW, MenuCommand.BELOW, MenuCommand.PREVIOUS);
    assertEquals(2, choice.get());
  }

  @Test
  public void testLeftAndRightDoNotPressButtons() {
    commands(MenuCommand.BELOW, MenuCommand.NEXT, MenuCommand.PREVIOUS);
    assertTrue(pressed.isEmpty());
  }

  @Test
  public void testHiddenMenuIgnoresCommands() {
    game.run(() -> menu.setEnabled(false));
    commands(MenuCommand.BELOW, MenuCommand.CONFIRM);
    assertTrue(pressed.isEmpty());
  }

  @Test
  public void testOpeningAPageClearsTheHighlight() {
    commands(MenuCommand.BELOW);
    game.run(() -> menu.open(new MenuPage("Next", List.of(MenuButton.always("Go", () -> { })),
        menu::back)));
    assertEquals(-1, (int) game.call(menu::getFocus));
  }
}
