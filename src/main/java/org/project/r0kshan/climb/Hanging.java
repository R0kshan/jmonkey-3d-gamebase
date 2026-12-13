package org.project.r0kshan.climb;

import com.jme3.math.Vector3f;
import java.util.Optional;

/** Hanging from a ledge: shimmies along it sideways, drops, or pulls up with the jump key. */
final class Hanging implements ClimbState {
  private static final float SHIMMY_SPEED = 1.2f;

  private final Climber climber;
  private Ledge ledge;
  private ClimbPhase phase = ClimbPhase.HANGING;

  private Hanging(final Climber climber, final Ledge ledge) {
    this.climber = climber;
    this.ledge = ledge;
  }

  /** Grabs the ledge, hanging no lower than lowestFeet. */
  /* default */ static Hanging grab(final Climber climber, final Ledge ledge,
      final float lowestFeet) {
    climber.face(ledge.facing());
    climber.moveTo(ledge.hangPosition(lowestFeet));
    return new Hanging(climber, ledge);
  }

  @Override
  public ClimbPhase getPhase() {
    return phase;
  }

  @Override
  public ClimbState update(final float tpf) {
    final ClimbInput controls = climber.getInput();
    ClimbState next = this;
    if (controls.drop()) {
      final Vector3f below = climber.stepBack(climber.getPosition(), ledge.normal());
      next = NotClimbing.landingAt(climber, below);
    } else if (controls.sideways() == 0) {
      phase = ClimbPhase.HANGING;
    } else {
      shimmy(Math.signum(controls.sideways()) * SHIMMY_SPEED * tpf);
    }
    return next;
  }

  @Override
  public ClimbState jump() {
    final boolean roomOnTop = LedgeFinder.hasRoomOnTop(climber.getSpace(), ledge);
    return roomOnTop ? new ClimbingUp(climber, ledge) : this;
  }

  private void shimmy(final float distance) {
    final Vector3f next = ledge.alongEdge(climber.getPosition(), distance);
    final Optional<Ledge> along = LedgeFinder.along(climber.getSpace(), ledge, next);
    along.ifPresent(found -> {
      ledge = found;
      climber.moveTo(next);
    });
    phase = along.isPresent() ? ClimbPhase.SHIMMYING : ClimbPhase.HANGING;
  }
}
