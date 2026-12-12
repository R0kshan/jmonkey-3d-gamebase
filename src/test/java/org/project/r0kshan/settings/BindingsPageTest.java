package org.project.r0kshan.settings;

import com.jme3.input.KeyInput;
import com.jme3.input.event.KeyInputEvent;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import junit.framework.TestCase;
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
public class BindingsPageTest extends TestCase {
  private final FakeGamepads pad = new FakeGamepads();
  private final Controls<TestAction> controls =
      new Controls<>(new ControlBindings<>(TestAction.class), TestAction.class, pad);
  private final AtomicInteger changes = new AtomicInteger();
  private final BindingsPage<TestAction> bindings = new BindingsPage<>(new MenuScreen(),
      controls, TestAction.class, code -> null, changes::incrementAndGet);
  private final MenuPage page = bindings.page();

  private MenuItem row(final String label) {
    return page.items().stream().filter(item -> item.label().equals(label)).findFirst()
        .orElseThrow();
  }

  private void tap(final int keyCode) {
    controls.getRawInput().onKeyEvent(new KeyInputEvent(keyCode, ' ', true, false));
    controls.getRawInput().onKeyEvent(new KeyInputEvent(keyCode, ' ', false, false));
    controls.update(0f);
  }

  public void testListsOnlyRebindableActionsThenResetAndBack() {
    assertEquals(List.of("Jump", "Fire", "Walk", "Reset to defaults", "Back"),
        page.items().stream().map(MenuItem::label).toList());
  }

  public void testEachRowShowsItsBindings() {
    assertEquals("Space  /  A", row("Jump").value());
  }

  public void testPressingARowWaitsForAKey() {
    row("Jump").press(true);
    assertEquals(BindingsPage.WAITING, row("Jump").value());
  }

  public void testOnlyThatRowWaits() {
    row("Jump").press(true);
    assertEquals("W  /  Left stick up", row("Walk").value());
  }

  public void testTheNextKeyBecomesTheBinding() {
    row("Jump").press(true);
    tap(KeyInput.KEY_J);
    assertEquals("J  /  A", row("Jump").value());
  }

  public void testAPadButtonBecomesThePadBinding() {
    row("Jump").press(true);
    pad.press(PadButton.NORTH);
    controls.update(0f);
    assertEquals("Space  /  Y", row("Jump").value());
  }

  public void testANewBindingIsKept() {
    row("Jump").press(true);
    tap(KeyInput.KEY_J);
    assertEquals(1, changes.get());
  }

  public void testEscapeKeepsTheOldBinding() {
    row("Jump").press(true);
    tap(KeyInput.KEY_ESCAPE);
    assertEquals("Space  /  A 0", row("Jump").value() + " " + changes.get());
  }

  public void testTakingAnotherActionsKeySwapsThem() {
    row("Jump").press(true);
    tap(KeyInput.KEY_W);
    assertEquals("Space  /  Left stick up", row("Walk").value());
  }

  public void testResetPutsTheDefaultsBack() {
    controls.getBindings().rebind(TestAction.JUMP, new Binding.Key(KeyInput.KEY_J));
    row("Reset to defaults").press(true);
    assertEquals("Space  /  A 1", row("Jump").value() + " " + changes.get());
  }
}
