package org.project.r0kshan.character;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.jme3.anim.AnimComposer;
import com.jme3.anim.tween.action.Action;
import com.jme3.scene.Spatial;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.project.r0kshan.TestAssets;
import org.project.r0kshan.climb.ClimbPhase;

/** Loads the mannequin and checks that the control plays the right clips on it. */
public class CharacterAnimationControlTest {
  private static final String MODEL = "Models/Mannequin/Mannequin.glb";
  private static final float FRAME = 1f / 60f;
  private static final Motion STANDING = new Motion(ClimbPhase.NONE, false, false, false, 0f, false, false, false);
  private static final Motion RUNNING = new Motion(ClimbPhase.NONE, true, false, false, 0f, false, false, false);

  private final AtomicReference<Motion> motion = new AtomicReference<>(STANDING);
  private final CharacterAnimationControl control = new CharacterAnimationControl(motion::get);
  private Spatial model;
  private AnimComposer composer;

  @BeforeEach
  protected void setUp() {
    model = TestAssets.create().loadModel(MODEL);
    model.addControl(control);
    composer = CharacterAnimationControl.findControl(model, AnimComposer.class);
  }

  private String playing(final String layer) {
    return composer.getCurrentAction(layer) == null ? null
        : composer.getLayer(layer).getCurrentActionName();
  }

  private void advance(final float seconds) {
    for (float time = 0; time < seconds; time += FRAME) {
      model.updateLogicalState(FRAME);
    }
  }

  @Test
  public void testModelHasEveryClip() {
    for (final CharacterClip clip : CharacterClip.values()) {
      assertTrue(composer.hasAnimClip(clip.getClipName()), clip.getClipName());
    }
  }

  @Test
  public void testPlaysTheClipForTheMotion() {
    advance(FRAME);
    assertEquals("Idle", playing(AnimComposer.DEFAULT_LAYER));
    motion.set(RUNNING);
    advance(FRAME);
    assertEquals("Run", playing(AnimComposer.DEFAULT_LAYER));
  }

  @Test
  public void testJumpPlaysToTheEndThenGivesWay() {
    motion.set(RUNNING);
    control.playJump();
    advance(0.5f);
    assertEquals("Jump", playing(AnimComposer.DEFAULT_LAYER));
    advance(1f);
    assertEquals("Run", playing(AnimComposer.DEFAULT_LAYER));
  }

  @Test
  public void testGrabbingALedgeMidJumpShowsTheHang() {
    control.playJump();
    advance(0.2f);
    motion.set(new Motion(ClimbPhase.HANGING, false, false, false, 0f, false, false, false));
    advance(FRAME);
    assertEquals("Hang", playing(AnimComposer.DEFAULT_LAYER));
  }

  @Test
  public void testHangingWithStrafeInputShowsShimmy() {
    motion.set(new Motion(ClimbPhase.HANGING, true, false, false, 0f, false, true, false));
    advance(FRAME);
    assertEquals("Climb_Left", playing(AnimComposer.DEFAULT_LAYER));
    motion.set(new Motion(ClimbPhase.HANGING, true, false, false, 0f, false, false, true));
    advance(FRAME);
    assertEquals("Climb_Right", playing(AnimComposer.DEFAULT_LAYER));
  }

  @Test
  public void testShimmyingPhaseShowsShimmy() {
    motion.set(new Motion(ClimbPhase.SHIMMYING_LEFT, false, false, false, 0f, false, false, false));
    advance(FRAME);
    assertEquals("Climb_Left", playing(AnimComposer.DEFAULT_LAYER));
    motion.set(new Motion(ClimbPhase.SHIMMYING_RIGHT, false, false, false, 0f, false, false, false));
    advance(FRAME);
    assertEquals("Climb_Right", playing(AnimComposer.DEFAULT_LAYER));
  }

  @Test
  public void testPickUpUsesTheUpperBodyOnlyAndOnce() {
    motion.set(RUNNING);
    advance(FRAME);
    control.playPickUp();
    advance(0.2f);
    assertEquals("PickUp", playing("UpperBody"));
    assertEquals("Run", playing(AnimComposer.DEFAULT_LAYER), "legs keep running");
    advance(1f);
    assertNull(playing("UpperBody"), "upper body released");
  }

  @Test
  public void testSprintScalesAnimationSpeed() {
    motion.set(new Motion(ClimbPhase.NONE, true, true, false, 0f, false, false, false));
    advance(FRAME);
    Action action = composer.getCurrentAction();
    assertEquals(1.6, action.getSpeed(), 1e-6);
  }

  @Test
  public void testRunUsesNormalSpeed() {
    motion.set(RUNNING);
    advance(FRAME);
    Action action = composer.getCurrentAction();
    assertEquals(1.0, action.getSpeed(), 1e-6);
  }
}
