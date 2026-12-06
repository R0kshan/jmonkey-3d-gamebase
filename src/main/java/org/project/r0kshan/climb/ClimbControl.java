package org.project.r0kshan.climb;

import com.jme3.bullet.PhysicsSpace;
import com.jme3.bullet.control.BetterCharacterControl;
import com.jme3.math.Quaternion;
import com.jme3.math.Vector3f;
import com.jme3.renderer.RenderManager;
import com.jme3.renderer.ViewPort;
import com.jme3.scene.Spatial;
import com.jme3.scene.control.AbstractControl;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Climbing as in Tomb Raider: run or jump into a ledge to grab it, hang, shimmy, pull up or
 * let go; waist-high ledges are climbed straight onto. Add it after the character's
 * {@link BetterCharacterControl}: while climbing it takes the character out of physics and
 * moves the model itself.
 */
public class ClimbControl extends AbstractControl {

  private static final float SHIMMY_SPEED = 1.2f;
  // Length of the climb-up animation: the move and the clip end together
  private static final float CLIMB_UP_TIME = 1f;
  // After letting go, the hands stay off ledges for a moment, so the fall can start
  private static final float REGRAB_DELAY = 0.6f;
  // The capsule is wider than the hanging body: step back this much before falling
  private static final float DROP_CLEARANCE = 0.15f;
  // Grabbing in mid-air, the body can drop this far to hang at full arm's length
  private static final float AIR_GRAB_DROP = 0.5f;

  private final Supplier<ClimbInput> input;
  private BetterCharacterControl body;
  private float groundFriction;
  private ClimbPhase phase = ClimbPhase.NONE;
  private Ledge ledge;
  private Vector3f climbStart;
  private float progress;
  private float regrabDelay;

  /**
   * Creates the control.
   *
   * @param input the player's climbing controls; read every frame
   */
  public ClimbControl(final Supplier<ClimbInput> input) {
    super();
    this.input = input;
  }

  @Override
  public void setSpatial(final Spatial newSpatial) {
    super.setSpatial(newSpatial);
    if (newSpatial != null) {
      body = newSpatial.getControl(BetterCharacterControl.class);
      if (body != null) {
        groundFriction = body.getRigidBody().getFriction();
      }
    }
  }

  /**
   * What the character is doing on a ledge.
   *
   * @return the current phase
   */
  public ClimbPhase getPhase() {
    return phase;
  }

  /**
   * Whether the character is on a ledge, so normal movement and jumping are off.
   *
   * @return true while hanging, shimmying or climbing up
   */
  public boolean isClimbing() {
    return phase != ClimbPhase.NONE;
  }

  /**
   * Pulls up onto the ledge, if hanging and there is room to stand on top.
   */
  public void climbUp() {
    final BetterCharacterControl character = body;
    final boolean hanging = phase == ClimbPhase.HANGING || phase == ClimbPhase.SHIMMYING;
    if (character != null && hanging
        && LedgeFinder.hasRoomOnTop(character.getPhysicsSpace(), ledge)) {
      startClimbUp();
    }
  }

  @Override
  protected void controlUpdate(final float tpf) {
    final BetterCharacterControl character = body;
    if (character != null && character.getPhysicsSpace() != null) {
      if (phase == ClimbPhase.NONE) {
        tryToGrab(character, tpf);
      } else if (phase == ClimbPhase.CLIMBING_UP) {
        continueClimbUp(character, tpf);
      } else {
        hang(character.getPhysicsSpace(), tpf);
      }
    }
  }

  @Override
  protected void controlRender(final RenderManager renderManager, final ViewPort viewPort) {
    // Nothing to draw: the model is moved, not drawn, here
  }

  /** Grabs or climbs onto a ledge the character is running or jumping into. */
  private void tryToGrab(final BetterCharacterControl character, final float tpf) {
    final boolean moving = input.get().moving();
    // Pushing into a wall, friction pins the character to it and kills a jump up to a ledge.
    // The character control steers by velocity, so friction is only needed to stand still on
    // slopes: keep it for that alone.
    final boolean standingStill = character.isOnGround() && !moving;
    character.getRigidBody().setFriction(standingStill ? groundFriction : 0f);
    regrabDelay = Math.max(0f, regrabDelay - tpf);
    if (regrabDelay <= 0 && moving) {
      final Vector3f feet = spatial.getWorldTranslation().clone();
      final PhysicsSpace space = character.getPhysicsSpace();
      LedgeFinder.find(space, feet, character.getViewDirection()).ifPresent(found -> {
        final LedgeReach reach = LedgeReach.forHeight(found.top() - feet.y);
        if (reach == LedgeReach.GRAB) {
          // From the ground the feet stay where they are; in the air they may drop a little
          final float lowest = character.isOnGround() ? feet.y : feet.y - AIR_GRAB_DROP;
          leavePhysics(character, found);
          spatial.setLocalTranslation(found.hangPosition(lowest));
          phase = ClimbPhase.HANGING;
        } else if (reach == LedgeReach.CLIMB_ONTO && LedgeFinder.hasRoomOnTop(space, found)) {
          leavePhysics(character, found);
          startClimbUp();
        }
      });
    }
  }

  /** Takes the character out of physics to move it by hand, facing the wall. */
  private void leavePhysics(final BetterCharacterControl character, final Ledge found) {
    character.setWalkDirection(Vector3f.ZERO);
    character.setEnabled(false);
    ledge = found;
    spatial.setLocalRotation(new Quaternion().lookAt(found.facing(), Vector3f.UNIT_Y));
  }

  private void hang(final PhysicsSpace space, final float tpf) {
    final ClimbInput controls = input.get();
    if (controls.drop()) {
      // Let go where the character hangs, stepped back so the capsule clears the wall
      letGo(spatial.getLocalTranslation().add(ledge.normal().multLocal(DROP_CLEARANCE)));
    } else if (controls.sideways() == 0) {
      phase = ClimbPhase.HANGING;
    } else {
      // Shimmy only while the ledge carries on that way; stop at its end
      final float distance = Math.signum(controls.sideways()) * SHIMMY_SPEED * tpf;
      final Vector3f next = ledge.alongEdge(spatial.getLocalTranslation(), distance);
      final Optional<Ledge> along = LedgeFinder.along(space, ledge, next);
      along.ifPresent(found -> {
        ledge = found;
        spatial.setLocalTranslation(next);
      });
      phase = along.isPresent() ? ClimbPhase.SHIMMYING : ClimbPhase.HANGING;
    }
  }

  private void startClimbUp() {
    climbStart = spatial.getLocalTranslation().clone();
    progress = 0;
    phase = ClimbPhase.CLIMBING_UP;
  }

  private void continueClimbUp(final BetterCharacterControl character, final float tpf) {
    progress = Math.min(ClimbPath.DONE, progress + tpf / CLIMB_UP_TIME);
    final Vector3f end = ledge.standPosition();
    spatial.setLocalTranslation(ClimbPath.position(climbStart, end, progress));
    if (progress >= ClimbPath.DONE) {
      letGo(end);
      character.setViewDirection(ledge.facing());
    }
  }

  /** Hands the character back to physics at a position, standing still. */
  private void letGo(final Vector3f position) {
    final BetterCharacterControl character = body;
    spatial.setLocalTranslation(position);
    phase = ClimbPhase.NONE;
    regrabDelay = REGRAB_DELAY;
    if (character != null) {
      // Takes its location and facing from the model
      character.setEnabled(true);
      character.getRigidBody().setLinearVelocity(Vector3f.ZERO);
    }
  }
}
