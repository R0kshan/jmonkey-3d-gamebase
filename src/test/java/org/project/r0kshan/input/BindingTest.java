package org.project.r0kshan.input;

import com.jme3.input.KeyInput;
import com.jme3.input.MouseInput;
import java.util.List;
import junit.framework.TestCase;

public class BindingTest extends TestCase {
  private static final List<Binding> EVERY_KIND = List.of(new Binding.Key(KeyInput.KEY_W),
      new Binding.Mouse(MouseInput.BUTTON_RIGHT), new Binding.Button(PadButton.NORTH),
      new Binding.Axis(PadAxis.LEFT_X, false), new Binding.Axis(PadAxis.RIGHT_TRIGGER, true));

  private static void assertRejected(final String code) {
    try {
      Binding.parse(code);
      fail("accepted " + code);
    } catch (IllegalArgumentException expected) {
      assertNotNull(expected.getMessage());
    }
  }

  public void testEveryKindReadsBackFromItsCode() {
    for (final Binding binding : EVERY_KIND) {
      assertEquals(binding, Binding.parse(binding.code()));
    }
  }

  public void testOnlyPadBindingsAreGamepad() {
    assertEquals(List.of(false, false, true, true, true),
        EVERY_KIND.stream().map(Binding::isGamepad).toList());
  }

  public void testKeyUsesTheKeyboardLayoutName() {
    assertEquals("Z", new Binding.Key(KeyInput.KEY_W).label(code -> "z"));
  }

  public void testKeyFallsBackToJmesNameWhenTheLayoutHasNone() {
    assertEquals("Space", new Binding.Key(KeyInput.KEY_SPACE).label(code -> null));
  }

  public void testUnknownLayoutNameFallsBackToo() {
    assertEquals("Space", new Binding.Key(KeyInput.KEY_SPACE).label(code -> "Unknown"));
  }

  public void testMouseButtonsHaveNames() {
    assertEquals("Right mouse", new Binding.Mouse(MouseInput.BUTTON_RIGHT).label(code -> ""));
  }

  public void testPadLabels() {
    assertEquals("Y, Left stick left, RT", String.join(", ", EVERY_KIND.subList(2, 5).stream()
        .map(binding -> binding.label(code -> "")).toList()));
  }

  public void testUnknownKindIsRejected() {
    assertRejected("joystick:3");
  }

  public void testIncompleteCodeIsRejected() {
    assertRejected("axis:LEFT_X");
  }

  public void testUnknownButtonIsRejected() {
    assertRejected("pad:Z");
  }

  public void testStickReachIsTheSignedTravel() {
    assertEquals("0.6 0.0", PadAxis.LEFT_Y.reach(-0.6f, false) + " "
        + PadAxis.LEFT_Y.reach(-0.6f, true));
  }

  public void testTriggerReachGoesFromRestToFull() {
    assertEquals("0.0 0.5 1.0", PadAxis.LEFT_TRIGGER.reach(-1f, true) + " "
        + PadAxis.LEFT_TRIGGER.reach(0f, true) + " " + PadAxis.LEFT_TRIGGER.reach(1f, true));
  }

  public void testIdleGamepadRestsEveryAxis() {
    assertEquals(0f, GamepadState.IDLE.reach(PadAxis.RIGHT_TRIGGER, true), 0f);
  }
}
