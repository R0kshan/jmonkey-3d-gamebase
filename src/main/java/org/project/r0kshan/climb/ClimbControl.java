package org.project.r0kshan.climb;

import com.jme3.renderer.RenderManager;
import com.jme3.renderer.ViewPort;
import com.jme3.scene.Spatial;
import com.jme3.scene.control.AbstractControl;
import java.util.function.Supplier;
import org.project.r0kshan.statemachine.StateMachine;

/**
 * Climbing as in Tomb Raider: grab ledges, hang, shimmy, pull up, and climb walls in any direction.
 * Each of these is a {@link ClimbState}; the character needs a {@code BetterCharacterControl}.
 */
public class ClimbControl extends AbstractControl {
  private final Climber climber;
  private final StateMachine<ClimbState> states;

  /**
   * Creates the control, climbing with these settings, reading the player's climbing controls from
   * input each frame.
   */
  public ClimbControl(final Supplier<ClimbInput> input, final ClimbSettings settings) {
    super();
    this.climber = new Climber(input, settings);
    this.states = new StateMachine<>(NotClimbing.ready(climber));
  }

  @Override
  public void setSpatial(final Spatial newSpatial) {
    super.setSpatial(newSpatial);
    if (newSpatial != null) {
      climber.attach(newSpatial);
    }
  }

  /** What the character is doing on a ledge or a climbing wall. */
  public ClimbPhase getPhase() {
    return states.getCurrent().getPhase();
  }

  /** Whether the character is climbing, so normal movement and jumping are off. */
  public boolean isClimbing() {
    return getPhase() != ClimbPhase.NONE;
  }

  /**
   * The jump key while climbing: pulls up from a ledge, if there is room to stand on top, or lets
   * go of a climbing wall.
   */
  public void jump() {
    if (climber.isInPhysicsSpace()) {
      states.switchTo(states.getCurrent().jump());
    }
  }

  @Override
  protected void controlUpdate(final float tpf) {
    if (climber.isInPhysicsSpace()) {
      states.update(tpf);
    }
  }

  @Override
  protected void controlRender(final RenderManager renderManager, final ViewPort viewPort) {
    // Intentionally empty
  }
}
