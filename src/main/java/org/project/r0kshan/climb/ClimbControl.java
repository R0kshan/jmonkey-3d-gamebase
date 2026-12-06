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
 * Climbing as in Tomb Raider: grab ledges, hang, shimmy, pull up, and climb walls in any direction.
 */
public class ClimbControl extends AbstractControl {
  private static final float SHIMMY_SPEED = 1.2f;
  private static final float WALL_CLIMB_SPEED = 0.8f;
  private static final float FACING_BLEND = 0.15f;
  private static final float REGRAB_DELAY = 0.6f;
  private static final float DROP_CLEARANCE = 0.15f;
  private static final float AIR_GRAB_DROP = 0.5f;

  private final Supplier<ClimbInput> input;
  private BetterCharacterControl body;
  private float groundFriction;
  private ClimbPhase phase = ClimbPhase.NONE;
  private Ledge ledge;
  private ClimbPath climbPath;
  private final Vector3f facing = new Vector3f(Vector3f.UNIT_Z);
  private float regrabDelay;

  /** Creates the control. */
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

  /** What the character is doing on a ledge or a climbing wall. */
  public ClimbPhase getPhase() {
    return phase;
  }

  /** Whether the character is climbing, so normal movement and jumping are off. */
  public boolean isClimbing() {
    return phase != ClimbPhase.NONE;
  }

  /**
   * The jump key while climbing: pulls up from a ledge, if there is room to stand on top, or lets
   * go of a climbing wall.
   */
  public void jump() {
    final BetterCharacterControl character = body;
    final boolean hanging = phase == ClimbPhase.HANGING || phase == ClimbPhase.SHIMMYING;
    if (phase.isOnWall()) {
      letGo(spatial.getLocalTranslation().subtract(facing.mult(DROP_CLEARANCE)));
    } else if (character != null && hanging
        && LedgeFinder.hasRoomOnTop(character.getPhysicsSpace(), ledge)) {
      startClimbUp(ledge);
    }
  }

  @Override
  protected void controlUpdate(final float tpf) {
    final BetterCharacterControl character = body;
    if (character != null && character.getPhysicsSpace() != null) {
      final PhysicsSpace space = character.getPhysicsSpace();
      final boolean climbedUp = phase == ClimbPhase.CLIMBING_UP && climbPath.isDone();
      if (climbedUp) {
        letGo(ledge.standPosition());
        character.setViewDirection(ledge.facing());
      } else if (phase == ClimbPhase.NONE) {
        tryToGrab(character, tpf);
      } else if (phase == ClimbPhase.CLIMBING_UP) {
        spatial.setLocalTranslation(climbPath.advance(tpf));
      } else if (phase.isOnWall()) {
        climbWall(space, tpf);
      } else {
        hang(space, tpf);
      }
    }
  }

  @Override
  protected void controlRender(final RenderManager renderManager, final ViewPort viewPort) {
    // Intentionally empty
  }

  private void tryToGrab(final BetterCharacterControl character, final float tpf) {
    final boolean moving = input.get().moving();
    final boolean standingStill = character.isOnGround() && !moving;
    character.getRigidBody().setFriction(standingStill ? groundFriction : 0f);
    regrabDelay = Math.max(0f, regrabDelay - tpf);
    if (regrabDelay <= 0 && moving) {
      final Vector3f feet = spatial.getWorldTranslation().clone();
      final PhysicsSpace space = character.getPhysicsSpace();
      final Vector3f view = character.getViewDirection();
      final Optional<Ledge> ahead = LedgeFinder.find(space, feet, view);
      final LedgeReach reach = ahead.map(found -> LedgeReach.forHeight(found.top() - feet.y))
          .orElse(LedgeReach.NONE);
      if (reach == LedgeReach.GRAB) {
        final float lowest = character.isOnGround() ? feet.y : feet.y - AIR_GRAB_DROP;
        leavePhysics(character, ahead.get().facing());
        ledge = ahead.get();
        spatial.setLocalTranslation(ledge.hangPosition(lowest));
        phase = ClimbPhase.HANGING;
      } else if (reach == LedgeReach.CLIMB_ONTO && LedgeFinder.hasRoomOnTop(space, ahead.get())) {
        leavePhysics(character, ahead.get().facing());
        startClimbUp(ahead.get());
      } else {
        WallFinder.find(space, feet, view).ifPresent(spot -> {
          leavePhysics(character, spot.facing());
          spatial.setLocalTranslation(spot.feet());
          phase = ClimbPhase.WALL_HOLDING;
        });
      }
    }
  }

  private void leavePhysics(final BetterCharacterControl character, final Vector3f wall) {
    character.setWalkDirection(Vector3f.ZERO);
    character.setEnabled(false);
    facing.set(wall);
    spatial.setLocalRotation(new Quaternion().lookAt(facing, Vector3f.UNIT_Y));
  }

  private void hang(final PhysicsSpace space, final float tpf) {
    final ClimbInput controls = input.get();
    if (controls.drop()) {
      letGo(spatial.getLocalTranslation().add(ledge.normal().multLocal(DROP_CLEARANCE)));
    } else if (controls.sideways() == 0) {
      phase = ClimbPhase.HANGING;
    } else {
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

  private void climbWall(final PhysicsSpace space, final float tpf) {
    final ClimbInput controls = input.get();
    final Vector3f feet = spatial.getLocalTranslation();
    final Vector3f move = Vector3f.UNIT_Y.mult(controls.vertical())
        .addLocal(Vector3f.UNIT_Y.cross(facing).multLocal(controls.sideways()));
    final Vector3f next = feet.add(move.normalize().multLocal(WALL_CLIMB_SPEED * tpf));
    final Optional<WallSpot> spot = WallFinder.find(space, next, facing);
    if (move.lengthSquared() == 0) {
      phase = ClimbPhase.WALL_HOLDING;
    } else if (controls.vertical() < 0 && WallFinder.isNearGround(space, next)) {
      letGo(next.subtract(facing.mult(DROP_CLEARANCE)));
    } else if (spot.isPresent()) {
      spatial.setLocalTranslation(spot.get().feet());
      facing.interpolateLocal(spot.get().facing(), FACING_BLEND).normalizeLocal();
      spatial.setLocalRotation(new Quaternion().lookAt(facing, Vector3f.UNIT_Y));
      phase = controls.vertical() < 0 ? ClimbPhase.WALL_DESCENDING : ClimbPhase.WALL_CLIMBING;
    } else {
      phase = ClimbPhase.WALL_HOLDING;
      LedgeFinder.find(space, feet, facing)
          .filter(top -> controls.vertical() > 0 && LedgeFinder.hasRoomOnTop(space, top))
          .ifPresent(this::startClimbUp);
    }
  }

  private void startClimbUp(final Ledge found) {
    ledge = found;
    climbPath = new ClimbPath(spatial.getLocalTranslation(), found.standPosition());
    phase = ClimbPhase.CLIMBING_UP;
  }

  private void letGo(final Vector3f position) {
    final BetterCharacterControl character = body;
    spatial.setLocalTranslation(position);
    phase = ClimbPhase.NONE;
    regrabDelay = REGRAB_DELAY;
    if (character != null) {
      character.setEnabled(true);
      character.getRigidBody().setLinearVelocity(Vector3f.ZERO);
    }
  }
}
