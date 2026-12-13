package org.project.r0kshan.character;

import com.jme3.anim.AnimComposer;
import com.jme3.scene.Spatial;
import java.util.concurrent.atomic.AtomicReference;
import junit.framework.TestCase;
import org.project.r0kshan.TestAssets;
import org.project.r0kshan.climb.ClimbPhase;

/** Loads the mannequin and checks that the control plays the right clips on it. */
public class CharacterAnimationControlTest extends TestCase {
  private static final String MODEL = "Models/Mannequin/Mannequin.glb";
  private static final float FRAME = 1f / 60f;
  private static final Motion STANDING = new Motion(ClimbPhase.NONE, false, false, false, 0f);
  private static final Motion RUNNING = new Motion(ClimbPhase.NONE, true, false, false, 0f);

  private final AtomicReference<Motion> motion = new AtomicReference<>(STANDING);
  private final CharacterAnimationControl control = 
      new CharacterAnimationControl(motion::get, CharacterModel.from(MODEL));
  private Spatial model;
  private AnimComposer composer;

  @Override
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

  public void testModelHasEveryClip() {
    for (final CharacterClip clip : CharacterClip.values()) {
      assertTrue(clip.getDefaultName(), composer.hasAnimClip(clip.getDefaultName()));
    }
  }

  public void testPlaysTheClipForTheMotion() {
    advance(FRAME);
    assertEquals("Idle", playing(AnimComposer.DEFAULT_LAYER));
    motion.set(RUNNING);
    advance(FRAME);
    assertEquals("Run", playing(AnimComposer.DEFAULT_LAYER));
  }

  public void testJumpPlaysToTheEndThenGivesWay() {
    motion.set(RUNNING);
    control.playJump();
    advance(0.5f);
    assertEquals("Jump", playing(AnimComposer.DEFAULT_LAYER));
    advance(1f);
    assertEquals("Run", playing(AnimComposer.DEFAULT_LAYER));
  }

  public void testGrabbingALedgeMidJumpShowsTheHang() {
    control.playJump();
    advance(0.2f);
    motion.set(new Motion(ClimbPhase.HANGING, false, false, false, 0f));
    advance(FRAME);
    assertEquals("Hang", playing(AnimComposer.DEFAULT_LAYER));
  }

  public void testPickUpUsesTheUpperBodyOnlyAndOnce() {
    motion.set(RUNNING);
    advance(FRAME);
    control.playPickUp();
    advance(0.2f);
    assertEquals("PickUp", playing("UpperBody"));
    assertEquals("legs keep running", "Run", playing(AnimComposer.DEFAULT_LAYER));
    advance(1f);
    assertNull("upper body released", playing("UpperBody"));
  }
}
