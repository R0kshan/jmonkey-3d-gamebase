package org.project.r0kshan.interaction;

import com.jme3.renderer.RenderManager;
import com.jme3.renderer.ViewPort;
import com.jme3.scene.control.AbstractControl;
import java.util.function.Consumer;

/**
 * Makes its spatial something the player can interact with: a verb shown in the prompt, such as
 * "Push" or "Open", and what happens when the player does it.
 */
public class InteractionControl extends AbstractControl {
  private final String verb;
  private final Consumer<Interaction> action;

  /** Creates the interaction with this verb and action. */
  public InteractionControl(final String verb, final Consumer<Interaction> action) {
    super();
    this.verb = verb;
    this.action = action;
  }

  /** The verb shown in the prompt. */
  public String getVerb() {
    return verb;
  }

  /** Does the interaction. */
  public void interact(final Interaction interaction) {
    action.accept(interaction);
  }

  @Override
  protected void controlUpdate(final float tpf) {
    // The interaction state finds and runs this control
  }

  @Override
  protected void controlRender(final RenderManager renderManager, final ViewPort viewPort) {
    // Nothing to draw
  }
}
