package org.project.r0kshan.menu;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import junit.framework.TestCase;
import org.project.r0kshan.Headless;

/** Moving through a page and pressing rows with commands, as the keyboard and gamepad do. */
public class MenuNavigationTest extends TestCase {
  private final List<String> pressed = new ArrayList<>();
  private final AtomicInteger choice = new AtomicInteger();
  private Headless<Headless.EmptyApp> game;
  private MenuScreen menu;

  @Override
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

  @Override
  protected void tearDown() {
    game.close();
  }

  private void commands(final MenuCommand... commands) {
    for (final MenuCommand command : commands) {
      game.run(() -> menu.navigate(command));
    }
  }

  public void testNothingIsHighlightedAtFirst() {
    assertEquals(-1, (int) game.call(menu::getFocus));
  }

  public void testDownHighlightsTheFirstRow() {
    commands(MenuCommand.BELOW);
    assertEquals(0, (int) game.call(menu::getFocus));
  }

  public void testDownSkipsTheDisabledRow() {
    commands(MenuCommand.BELOW, MenuCommand.BELOW);
    assertEquals(2, (int) game.call(menu::getFocus));
  }

  public void testConfirmPressesTheHighlightedRow() {
    commands(MenuCommand.ABOVE, MenuCommand.CONFIRM);
    assertEquals(List.of("Last"), pressed);
  }

  public void testConfirmWithNothingHighlightedDoesNothing() {
    commands(MenuCommand.CONFIRM);
    assertTrue(pressed.isEmpty());
  }

  public void testRightPicksTheNextChoice() {
    commands(MenuCommand.BELOW, MenuCommand.BELOW, MenuCommand.NEXT);
    assertEquals(1, choice.get());
  }

  public void testLeftPicksThePreviousChoice() {
    commands(MenuCommand.BELOW, MenuCommand.BELOW, MenuCommand.PREVIOUS);
    assertEquals(2, choice.get());
  }

  public void testLeftAndRightDoNotPressButtons() {
    commands(MenuCommand.BELOW, MenuCommand.NEXT, MenuCommand.PREVIOUS);
    assertTrue(pressed.isEmpty());
  }

  public void testHiddenMenuIgnoresCommands() {
    game.run(() -> menu.setEnabled(false));
    commands(MenuCommand.BELOW, MenuCommand.CONFIRM);
    assertTrue(pressed.isEmpty());
  }

  public void testOpeningAPageClearsTheHighlight() {
    commands(MenuCommand.BELOW);
    game.run(() -> menu.open(new MenuPage("Next", List.of(MenuButton.always("Go", () -> { })),
        menu::back)));
    assertEquals(-1, (int) game.call(menu::getFocus));
  }
}
