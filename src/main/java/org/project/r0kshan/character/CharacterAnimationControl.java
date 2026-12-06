package org.project.r0kshan.character;

import com.jme3.anim.AnimComposer;
import com.jme3.anim.ArmatureMask;
import com.jme3.anim.SkinningControl;
import com.jme3.renderer.RenderManager;
import com.jme3.renderer.ViewPort;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.scene.control.AbstractControl;
import com.jme3.scene.control.Control;
import java.util.function.Supplier;

/**
 * Plays the character's animations: the full-body clip that fits its motion each frame, jumps
 * on request, and pick-ups on the upper body only, so the legs keep running.
 *
 * <p>Add it to the character's model; it finds the model's {@link AnimComposer} itself. Clips
 * the model does not have are skipped.
 */
public class CharacterAnimationControl extends AbstractControl {

  private static final String UPPER_BODY = "UpperBody";
  // The pick-up layer moves this joint and everything above it
  private static final String UPPER_BODY_ROOT = "Spine";

  private final Supplier<Motion> motion;
  private AnimComposer composer;
  private float jumpTimeLeft;

  /**
   * Creates the control.
   *
   * @param motion what the character is doing; read every frame
   */
  public CharacterAnimationControl(final Supplier<Motion> motion) {
    super();
    this.motion = motion;
  }

  @Override
  public void setSpatial(final Spatial newSpatial) {
    super.setSpatial(newSpatial);
    if (newSpatial != null) {
      composer = findControl(newSpatial, AnimComposer.class);
      final SkinningControl skinning = findControl(newSpatial, SkinningControl.class);
      if (composer != null && skinning != null) {
        // Drop whatever the model started with; the first update picks the right clip
        composer.reset();
        composer.makeLayer(UPPER_BODY,
            ArmatureMask.createMask(skinning.getArmature(), UPPER_BODY_ROOT));
      }
    }
  }

  @Override
  protected void controlUpdate(final float tpf) {
    final AnimComposer anim = composer;
    if (anim != null) {
      final Motion now = motion.get();
      // Grabbing a ledge mid-jump ends the jump
      jumpTimeLeft = now.isClimbing() ? 0f : Math.max(0f, jumpTimeLeft - tpf);
      final String clip = (jumpTimeLeft > 0 ? CharacterClip.JUMP : now.clip()).getClipName();
      // Switching to the clip already playing would restart it every frame
      final String current = anim.getLayer(AnimComposer.DEFAULT_LAYER).getCurrentActionName();
      if (!clip.equals(current) && anim.hasAnimClip(clip)) {
        anim.setCurrentAction(clip);
      }
    }
  }

  @Override
  protected void controlRender(final RenderManager renderManager, final ViewPort viewPort) {
    // Nothing to draw: the composer animates the model
  }

  /**
   * Plays the jump from its start, over any other full-body clip until it ends.
   */
  public void playJump() {
    final AnimComposer anim = composer;
    final String jump = CharacterClip.JUMP.getClipName();
    if (anim != null && anim.hasAnimClip(jump)) {
      // Not looping, and always from the start, even straight after another jump
      anim.setCurrentAction(jump, AnimComposer.DEFAULT_LAYER, false);
      jumpTimeLeft = (float) anim.getAnimClip(jump).getLength();
    }
  }

  /**
   * Plays the pick-up once on the upper body; the legs carry on with their clip.
   */
  public void playPickUp() {
    final AnimComposer anim = composer;
    final String pickUp = CharacterClip.PICK_UP.getClipName();
    if (anim != null && anim.hasAnimClip(pickUp) && anim.getLayerNames().contains(UPPER_BODY)) {
      // Not looping: the layer lets go of the upper body when the clip ends
      anim.setCurrentAction(pickUp, UPPER_BODY, false);
    }
  }

  /* default */ static <T extends Control> T findControl(final Spatial spatial,
      final Class<T> type) {
    T control = spatial.getControl(type);
    if (control == null && spatial instanceof Node node) {
      for (final Spatial child : node.getChildren()) {
        control = findControl(child, type);
        if (control != null) {
          break;
        }
      }
    }
    return control;
  }
}
