package org.project.r0kshan.climb;

import com.jme3.bullet.PhysicsSpace;
import com.jme3.math.Vector3f;
import java.util.Optional;

/**
 * On a climbing wall: climbs in any direction along its face, turning with it, steps off at the
 * bottom, pulls up at the top, and lets go with the jump key.
 */
final class OnWall implements ClimbState {
  private static final float FACING_BLEND = 0.15f;

  private final Climber climber;
  private ClimbPhase phase = ClimbPhase.WALL_HOLDING;

  private OnWall(final Climber climber) {
    this.climber = climber;
  }

  /* default */ static OnWall holdAt(final Climber climber, final WallSpot spot) {
    climber.face(spot.facing());
    climber.moveTo(spot.feet());
    return new OnWall(climber);
  }

  @Override
  public ClimbPhase getPhase() {
    return phase;
  }

  @Override
  public ClimbState jump() {
    return NotClimbing.landingAt(climber,
        climber.stepBack(climber.getPosition(), climber.getFacing().negateLocal()));
  }

  @Override
  public ClimbState update(final float tpf) {
    final ClimbInput controls = climber.getInput();
    final PhysicsSpace space = climber.getSpace();
    final Vector3f feet = climber.getPosition();
    final Vector3f facing = climber.getFacing();
    final Vector3f move = Vector3f.UNIT_Y.mult(controls.vertical())
        .addLocal(Vector3f.UNIT_Y.cross(facing).multLocal(controls.sideways()));
    final float step = climber.getSettings().wallClimbSpeed() * tpf;
    final Vector3f next = feet.add(move.normalize().multLocal(step));
    final Optional<WallSpot> spot = WallFinder.find(space, next, facing);
    ClimbState state = this;
    if (move.lengthSquared() == 0) {
      phase = ClimbPhase.WALL_HOLDING;
    } else if (controls.vertical() < 0 && WallFinder.isNearGround(space, next)) {
      state = NotClimbing.landingAt(climber, climber.stepBack(next, facing.negate()));
    } else if (spot.isPresent()) {
      climber.moveTo(spot.get().feet());
      climber.turnToward(spot.get().facing(), FACING_BLEND);
      phase = controls.vertical() < 0 ? ClimbPhase.WALL_DESCENDING : ClimbPhase.WALL_CLIMBING;
    } else {
      phase = ClimbPhase.WALL_HOLDING;
      state = climber.ledgeAhead(feet, facing)
          .filter(top -> controls.vertical() > 0 && LedgeFinder.hasRoomOnTop(space, top))
          .<ClimbState>map(top -> new ClimbingUp(climber, top)).orElse(this);
    }
    return state;
  }
}
