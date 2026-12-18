package org.project.r0kshan.input;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.jme3.input.KeyInput;
import com.jme3.input.MouseInput;
import com.jme3.input.event.KeyInputEvent;
import com.jme3.input.event.MouseButtonEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** The controls of a small game, fed with key, mouse and gamepad input, one frame at a time. */
public class ControlsTest {
  private final FakeGamepads pad = new FakeGamepads();
  private final Controls<TestAction> controls =
      new Controls<>(new ControlBindings<>(TestAction.class), TestAction.class, pad);
  private final AtomicInteger jumps = new AtomicInteger();
  private final List<Binding> captured = new ArrayList<>();
  private final AtomicInteger cancels = new AtomicInteger();

  @BeforeEach
  protected void setUp() {
    controls.onPress(TestAction.JUMP, jumps::incrementAndGet);
  }

  private void key(final int keyCode, final boolean pressed) {
    controls.getRawInput().onKeyEvent(new KeyInputEvent(keyCode, ' ', pressed, false));
  }

  private void tap(final int keyCode) {
    key(keyCode, true);
    key(keyCode, false);
  }

  private void frame() {
    controls.update(0f);
  }

  private void waitForBinding() {
    controls.capture(captured::add, cancels::incrementAndGet);
  }

  @Test
  public void testHeldKeyHoldsItsAction() {
    key(KeyInput.KEY_W, true);
    frame();
    assertTrue(controls.isHeld(TestAction.WALK));
  }

  @Test
  public void testReleasedKeyLetsGo() {
    key(KeyInput.KEY_W, true);
    frame();
    key(KeyInput.KEY_W, false);
    frame();
    assertFalse(controls.isHeld(TestAction.WALK));
  }

  @Test
  public void testPressRunsTheListenerOnce() {
    key(KeyInput.KEY_SPACE, true);
    frame();
    frame();
    assertEquals(1, jumps.get());
  }

  @Test
  public void testTapWithinOneFrameStillCounts() {
    tap(KeyInput.KEY_SPACE);
    frame();
    assertEquals(1, jumps.get());
  }

  @Test
  public void testHeldKeyDoesNotRepeat() {
    key(KeyInput.KEY_SPACE, true);
    controls.getRawInput().onKeyEvent(new KeyInputEvent(KeyInput.KEY_SPACE, ' ', true, true));
    frame();
    assertEquals(1, jumps.get());
  }

  @Test
  public void testMouseButtonHoldsItsAction() {
    controls.getRawInput().onMouseButtonEvent(
        new MouseButtonEvent(MouseInput.BUTTON_LEFT, true, 0, 0));
    frame();
    assertTrue(controls.isHeld(TestAction.FIRE));
  }

  @Test
  public void testPadButtonPressRunsTheListener() {
    pad.press(PadButton.SOUTH);
    frame();
    frame();
    assertEquals(1, jumps.get());
  }

  @Test
  public void testPadButtonPressedAgainRunsItAgain() {
    pad.press(PadButton.SOUTH);
    frame();
    pad.release(PadButton.SOUTH);
    frame();
    pad.press(PadButton.SOUTH);
    frame();
    assertEquals(2, jumps.get());
  }

  @Test
  public void testTriggerPastHalfwayHoldsItsAction() {
    pad.push(PadAxis.RIGHT_TRIGGER, 0.2f);
    frame();
    assertTrue(controls.isHeld(TestAction.FIRE));
  }

  @Test
  public void testStickValueIsAnalogPastTheDeadZone() {
    pad.push(PadAxis.LEFT_Y, -0.575f);
    frame();
    assertEquals(0.5f, controls.value(TestAction.WALK), 1e-3f);
  }

  @Test
  public void testDeadZoneComesFromTheGame() {
    controls.setDeadZone(() -> 0.5);
    pad.push(PadAxis.LEFT_Y, -0.45f);
    frame();
    assertEquals(0f, controls.value(TestAction.WALK), 0f);
    pad.push(PadAxis.LEFT_Y, -0.75f);
    frame();
    assertEquals(0.5f, controls.value(TestAction.WALK), 1e-3f);
  }

  @Test
  public void testKeyValueIsFull() {
    key(KeyInput.KEY_W, true);
    frame();
    assertEquals(1f, controls.value(TestAction.WALK), 0f);
  }

  @Test
  public void testUnpluggedGamepadLetsGo() {
    pad.press(PadButton.START);
    frame();
    pad.setConnected(false);
    frame();
    assertFalse(controls.isHeld(TestAction.MENU));
  }

  @Test
  public void testCancelledListenerStops() {
    final AtomicInteger menus = new AtomicInteger();
    final Subscription subscription = controls.onPress(TestAction.MENU, menus::incrementAndGet);
    subscription.cancel();
    tap(KeyInput.KEY_ESCAPE);
    frame();
    assertEquals(0, menus.get());
  }

  @Test
  public void testListenerMaySubscribeWhileRunning() {
    controls.onPress(TestAction.JUMP, () -> controls.onPress(TestAction.JUMP, () -> { }));
    tap(KeyInput.KEY_SPACE);
    frame();
    assertEquals(1, jumps.get());
  }

  @Test
  public void testCaptureTakesTheNextKey() {
    waitForBinding();
    tap(KeyInput.KEY_J);
    frame();
    assertEquals(List.of(new Binding.Key(KeyInput.KEY_J)), captured);
  }

  @Test
  public void testCaptureTakesAPadButton() {
    waitForBinding();
    pad.press(PadButton.NORTH);
    frame();
    assertEquals(List.of(new Binding.Button(PadButton.NORTH)), captured);
  }

  @Test
  public void testCaptureTakesAStickPush() {
    waitForBinding();
    pad.push(PadAxis.RIGHT_X, 0.9f);
    frame();
    assertEquals(List.of(new Binding.Axis(PadAxis.RIGHT_X, true)), captured);
  }

  @Test
  public void testCaptureIgnoresAButtonAlreadyHeld() {
    pad.press(PadButton.SOUTH);
    frame();
    waitForBinding();
    frame();
    assertTrue(captured.isEmpty());
  }

  @Test
  public void testEscapeCancelsTheCapture() {
    waitForBinding();
    tap(KeyInput.KEY_ESCAPE);
    frame();
    assertEquals("0 1", captured.size() + " " + cancels.get());
  }

  @Test
  public void testCapturedKeyTriggersNoAction() {
    waitForBinding();
    tap(KeyInput.KEY_SPACE);
    frame();
    assertEquals(0, jumps.get());
  }

  @Test
  public void testCaptureEndsAfterOneKey() {
    waitForBinding();
    tap(KeyInput.KEY_J);
    frame();
    tap(KeyInput.KEY_SPACE);
    frame();
    assertEquals("1 1", captured.size() + " " + jumps.get());
  }

  @Test
  public void testDisablingLetsGoOfEverything() {
    key(KeyInput.KEY_W, true);
    frame();
    controls.setEnabled(false);
    assertFalse(controls.isHeld(TestAction.WALK));
  }
}
