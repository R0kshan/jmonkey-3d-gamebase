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
  private ClimbPhase phase = ClimbPhase.NONE;
  private Ledge ledge;
  private ClimbPath climbPath;
  private final Vector3f facing = new Vector3f(Vector3f.UNIT_Z);
  private final Quaternion rotation = new Quaternion();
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
        climbWall(character, space, tpf);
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
    regrabDelay = Math.max(0f, regrabDelay - tpf);
    if (regrabDelay <= 0 && input.get().moving()) {
      final Vector3f feet = spatial.getWorldTranslation().clone();
      final PhysicsSpace space = character.getPhysicsSpace();
      final Optional<Ledge> ahead = LedgeFinder.find(space, feet, character.getViewDirection());
      final LedgeReach reach = ahead.map(found -> LedgeReach.forHeight(found.top() - feet.y))
          .orElse(LedgeReach.NONE);
      if (reach == LedgeReach.GRAB) {
        ledge = ahead.get();
        final float lowest = character.isOnGround() ? feet.y : feet.y - AIR_GRAB_DROP;
        holdOn(character, ledge.facing(), ledge.hangPosition(lowest), ClimbPhase.HANGING);
      } else if (reach == LedgeReach.CLIMB_ONTO && LedgeFinder.hasRoomOnTop(space, ahead.get())) {
        holdOn(character, ahead.get().facing(), feet, ClimbPhase.HANGING);
        startClimbUp(ahead.get());
      } else {
        WallFinder.find(space, feet, character.getViewDirection())
            .ifPresent(spot ->
                holdOn(character, spot.facing(), spot.feet(), ClimbPhase.WALL_HOLDING));
      }
    }
  }

  /** Holds the character out of physics, facing this wall, at this position. */
  private void holdOn(final BetterCharacterControl character, final Vector3f wall,
      final Vector3f position, final ClimbPhase holding) {
    character.setWalkDirection(Vector3f.ZERO);
    character.setEnabled(false);
    facing.set(wall);
    spatial.setLocalRotation(rotation.lookAt(facing, Vector3f.UNIT_Y));
    spatial.setLocalTranslation(position);
    phase = holding;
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

  private void climbWall(final BetterCharacterControl character, final PhysicsSpace space,
      final float tpf) {
    final ClimbInput controls = input.get();
    final Vector3f feet = spatial.getLocalTranslation();
    final Vector3f move = Vector3f.UNIT_Y.mult(controls.vertical())
        .addLocal(Vector3f.UNIT_Y.cross(facing).multLocal(controls.sideways()));
    final Vector3f next = feet.add(move.normalize().multLocal(WALL_CLIMB_SPEED * tpf));
    final Optional<WallSpot> spot = WallFinder.find(space, next, facing);
    phase = ClimbPhase.WALL_HOLDING;
    if (controls.vertical() < 0 && WallFinder.isNearGround(space, next)) {
      letGo(next.subtract(facing.mult(DROP_CLEARANCE)));
    } else if (spot.isPresent() && move.lengthSquared() > 0) {
      holdOn(character,
          facing.interpolateLocal(spot.get().facing(), FACING_BLEND).normalizeLocal(),
          spot.get().feet(),
          controls.vertical() < 0 ? ClimbPhase.WALL_DESCENDING : ClimbPhase.WALL_CLIMBING);
    } else if (controls.vertical() > 0) {
      LedgeFinder.find(space, feet, facing)
          .filter(top -> LedgeFinder.hasRoomOnTop(space, top))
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
