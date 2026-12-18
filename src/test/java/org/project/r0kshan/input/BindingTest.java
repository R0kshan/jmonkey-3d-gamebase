package org.project.r0kshan.input;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.fail;

import com.jme3.input.KeyInput;
import com.jme3.input.MouseInput;
import java.util.List;
import org.junit.jupiter.api.Test;

public class BindingTest {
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

  @Test
  public void testEveryKindReadsBackFromItsCode() {
    for (final Binding binding : EVERY_KIND) {
      assertEquals(binding, Binding.parse(binding.code()));
    }
  }

  @Test
  public void testOnlyPadBindingsAreGamepad() {
    assertEquals(List.of(false, false, true, true, true),
        EVERY_KIND.stream().map(Binding::isGamepad).toList());
  }

  @Test
  public void testKeyUsesTheKeyboardLayoutName() {
    assertEquals("Z", new Binding.Key(KeyInput.KEY_W).label(code -> "z"));
  }

  @Test
  public void testKeyFallsBackToJmesNameWhenTheLayoutHasNone() {
    assertEquals("Space", new Binding.Key(KeyInput.KEY_SPACE).label(code -> null));
  }

  @Test
  public void testUnknownLayoutNameFallsBackToo() {
    assertEquals("Space", new Binding.Key(KeyInput.KEY_SPACE).label(code -> "Unknown"));
  }

  @Test
  public void testMouseButtonsHaveNames() {
    assertEquals("Right mouse", new Binding.Mouse(MouseInput.BUTTON_RIGHT).label(code -> ""));
  }

  @Test
  public void testPadLabels() {
    assertEquals("Y, Left stick left, RT", String.join(", ", EVERY_KIND.subList(2, 5).stream()
        .map(binding -> binding.label(code -> "")).toList()));
  }

  @Test
  public void testUnknownKindIsRejected() {
    assertRejected("joystick:3");
  }

  @Test
  public void testIncompleteCodeIsRejected() {
    assertRejected("axis:LEFT_X");
  }

  @Test
  public void testUnknownButtonIsRejected() {
    assertRejected("pad:Z");
  }

  @Test
  public void testStickReachIsTheSignedTravel() {
    assertEquals("0.6 0.0", PadAxis.LEFT_Y.reach(-0.6f, false) + " "
        + PadAxis.LEFT_Y.reach(-0.6f, true));
  }

  @Test
  public void testTriggerReachGoesFromRestToFull() {
    assertEquals("0.0 0.5 1.0", PadAxis.LEFT_TRIGGER.reach(-1f, true) + " "
        + PadAxis.LEFT_TRIGGER.reach(0f, true) + " " + PadAxis.LEFT_TRIGGER.reach(1f, true));
  }

  @Test
  public void testIdleGamepadRestsEveryAxis() {
    assertEquals(0f, GamepadState.IDLE.reach(PadAxis.RIGHT_TRIGGER, true), 0f);
  }
}
