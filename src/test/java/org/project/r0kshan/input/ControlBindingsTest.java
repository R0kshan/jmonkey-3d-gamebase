package org.project.r0kshan.input;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.jme3.input.KeyInput;
import com.jme3.system.AppSettings;
import java.util.List;
import org.junit.jupiter.api.Test;

public class ControlBindingsTest {
  private static final Binding SPACE = new Binding.Key(KeyInput.KEY_SPACE);
  private static final Binding W_KEY = new Binding.Key(KeyInput.KEY_W);
  private static final Binding J_KEY = new Binding.Key(KeyInput.KEY_J);
  private static final Binding PAD_A = new Binding.Button(PadButton.SOUTH);
  private static final Binding PAD_B = new Binding.Button(PadButton.EAST);

  private final ControlBindings<TestAction> bindings = new ControlBindings<>(TestAction.class);

  @Test
  public void testStartsAtTheDefaults() {
    assertEquals(List.of(SPACE, PAD_A), bindings.getBindings(TestAction.JUMP));
  }

  @Test
  public void testRebindingAKeyReplacesOnlyTheKey() {
    bindings.rebind(TestAction.JUMP, J_KEY);
    assertEquals(List.of(J_KEY, PAD_A), bindings.getBindings(TestAction.JUMP));
  }

  @Test
  public void testRebindingAPadButtonReplacesOnlyThePadButton() {
    bindings.rebind(TestAction.JUMP, PAD_B);
    assertEquals(List.of(SPACE, PAD_B), bindings.getBindings(TestAction.JUMP));
  }

  @Test
  public void testTakingAnotherActionsKeySwapsThem() {
    bindings.rebind(TestAction.JUMP, W_KEY);
    assertEquals(List.of(SPACE, new Binding.Axis(PadAxis.LEFT_Y, false)),
        bindings.getBindings(TestAction.WALK));
  }

  @Test
  public void testAKeyTriggersOneRebindableActionOnly() {
    bindings.rebind(TestAction.JUMP, W_KEY);
    assertEquals(TestAction.JUMP, bindings.boundTo(W_KEY, "Play").orElseThrow());
  }

  @Test
  public void testActionsOfAnotherGroupKeepASharedBinding() {
    bindings.rebind(TestAction.JUMP, new Binding.Key(KeyInput.KEY_RETURN));
    assertEquals(List.of(new Binding.Key(KeyInput.KEY_RETURN), PAD_A),
        bindings.getBindings(TestAction.CHOOSE));
  }

  @Test
  public void testResettingAGroupLeavesTheOthers() {
    bindings.rebind(TestAction.JUMP, J_KEY);
    bindings.rebind(TestAction.CHOOSE, PAD_B);
    bindings.resetToDefaults("Menu");
    assertEquals(List.of(List.of(J_KEY, PAD_A), TestAction.CHOOSE.getDefaults()),
        List.of(bindings.getBindings(TestAction.JUMP), bindings.getBindings(TestAction.CHOOSE)));
  }

  @Test
  public void testFixedActionsKeepTheirKeysWhenShared() {
    bindings.rebind(TestAction.JUMP, new Binding.Key(KeyInput.KEY_ESCAPE));
    assertTrue(bindings.getBindings(TestAction.MENU)
        .contains(new Binding.Key(KeyInput.KEY_ESCAPE)));
  }

  @Test
  public void testRebindingTheSameKeyChangesNothing() {
    bindings.rebind(TestAction.JUMP, SPACE);
    assertEquals(List.of(SPACE, PAD_A), bindings.getBindings(TestAction.JUMP));
  }

  @Test
  public void testResetGoesBackToTheDefaults() {
    bindings.rebind(TestAction.JUMP, J_KEY);
    bindings.resetToDefaults();
    assertEquals(List.of(SPACE, PAD_A), bindings.getBindings(TestAction.JUMP));
  }

  @Test
  public void testSavedBindingsLoadBack() {
    bindings.rebind(TestAction.JUMP, J_KEY);
    bindings.rebind(TestAction.FIRE, PAD_B);
    final AppSettings settings = new AppSettings(true);
    bindings.save(settings);
    final ControlBindings<TestAction> loaded = new ControlBindings<>(TestAction.class);
    loaded.load(settings);
    assertEquals(bindings.getBindings(TestAction.FIRE), loaded.getBindings(TestAction.FIRE));
  }

  @Test
  public void testUnreadableSavedBindingsKeepTheDefaults() {
    final AppSettings settings = new AppSettings(true);
    settings.putString("Control.JUMP", "key:32,warp:9");
    bindings.load(settings);
    assertEquals(List.of(SPACE, PAD_A), bindings.getBindings(TestAction.JUMP));
  }

  @Test
  public void testFixedActionsIgnoreSavedBindings() {
    final AppSettings settings = new AppSettings(true);
    settings.putString("Control.MENU", "key:" + KeyInput.KEY_J);
    bindings.load(settings);
    assertEquals(TestAction.MENU.getDefaults(), bindings.getBindings(TestAction.MENU));
  }

  @Test
  public void testDescribeShowsKeyboardThenGamepad() {
    assertEquals("Space  /  A", bindings.describe(TestAction.JUMP, code -> null));
  }
}
