package org.project.r0kshan.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.jme3.input.KeyInput;
import com.jme3.input.event.KeyInputEvent;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.project.r0kshan.input.Binding;
import org.project.r0kshan.input.ControlBindings;
import org.project.r0kshan.input.Controls;
import org.project.r0kshan.input.FakeGamepads;
import org.project.r0kshan.input.PadButton;
import org.project.r0kshan.input.TestAction;
import org.project.r0kshan.menu.MenuItem;
import org.project.r0kshan.menu.MenuPage;
import org.project.r0kshan.menu.MenuScreen;

/** The key bindings page works for any game's actions: here a small test game's. */
public class BindingsPageTest {
  private final FakeGamepads pad = new FakeGamepads();
  private final Controls<TestAction> controls =
      new Controls<>(new ControlBindings<>(TestAction.class), TestAction.class, pad);
  private final AtomicInteger changes = new AtomicInteger();
  private final BindingsPage<TestAction> bindings = new BindingsPage<>(new MenuScreen(),
      controls, TestAction.class, code -> null, changes::incrementAndGet);
  private final MenuPage page = bindings.page("Play");

  private MenuItem row(final String label) {
    return page.items().stream().filter(item -> item.label().equals(label)).findFirst()
        .orElseThrow();
  }

  private void tap(final int keyCode) {
    controls.getRawInput().onKeyEvent(new KeyInputEvent(keyCode, ' ', true, false));
    controls.getRawInput().onKeyEvent(new KeyInputEvent(keyCode, ' ', false, false));
    controls.update(0f);
  }

  @Test
  public void testListsOnlyRebindableActionsThenResetAndBack() {
    assertEquals(List.of("Jump", "Fire", "Walk", "Reset to defaults", "Back"),
        page.items().stream().map(MenuItem::label).toList());
  }

  @Test
  public void testThereIsAPagePerGroup() {
    assertEquals(List.of("Play", "Menu"), bindings.groups());
  }

  @Test
  public void testAGroupsPageListsOnlyItsActions() {
    final MenuPage menuPage = bindings.page("Menu");
    assertEquals("Menu bindings: Choose, Reset to defaults, Back", menuPage.title() + ": "
        + String.join(", ", menuPage.items().stream().map(MenuItem::label).toList()));
  }

  @Test
  public void testResetLeavesTheOtherGroups() {
    controls.getBindings().rebind(TestAction.CHOOSE, new Binding.Key(KeyInput.KEY_J));
    row("Reset to defaults").press(true);
    assertEquals(List.of(new Binding.Key(KeyInput.KEY_J), new Binding.Button(PadButton.SOUTH)),
        controls.getBindings().getBindings(TestAction.CHOOSE));
  }

  @Test
  public void testEachRowShowsItsBindings() {
    assertEquals("Space  /  A", row("Jump").value());
  }

  @Test
  public void testPressingARowWaitsForAKey() {
    row("Jump").press(true);
    assertEquals(BindingsPage.WAITING, row("Jump").value());
  }

  @Test
  public void testOnlyThatRowWaits() {
    row("Jump").press(true);
    assertEquals("W  /  Left stick up", row("Walk").value());
  }

  @Test
  public void testTheNextKeyBecomesTheBinding() {
    row("Jump").press(true);
    tap(KeyInput.KEY_J);
    assertEquals("J  /  A", row("Jump").value());
  }

  @Test
  public void testAPadButtonBecomesThePadBinding() {
    row("Jump").press(true);
    pad.press(PadButton.NORTH);
    controls.update(0f);
    assertEquals("Space  /  Y", row("Jump").value());
  }

  @Test
  public void testANewBindingIsKept() {
    row("Jump").press(true);
    tap(KeyInput.KEY_J);
    assertEquals(1, changes.get());
  }

  @Test
  public void testEscapeKeepsTheOldBinding() {
    row("Jump").press(true);
    tap(KeyInput.KEY_ESCAPE);
    assertEquals("Space  /  A 0", row("Jump").value() + " " + changes.get());
  }

  @Test
  public void testTakingAnotherActionsKeySwapsThem() {
    row("Jump").press(true);
    tap(KeyInput.KEY_W);
    assertEquals("Space  /  Left stick up", row("Walk").value());
  }

  @Test
  public void testResetPutsTheDefaultsBack() {
    controls.getBindings().rebind(TestAction.JUMP, new Binding.Key(KeyInput.KEY_J));
    row("Reset to defaults").press(true);
    assertEquals("Space  /  A 1", row("Jump").value() + " " + changes.get());
  }
}
