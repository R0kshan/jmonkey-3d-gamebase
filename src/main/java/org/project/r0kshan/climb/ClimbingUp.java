package org.project.r0kshan.climb;

/** Pulling up onto a ledge, along a set path, then standing on top facing away from the edge. */
final class ClimbingUp implements ClimbState {
  private final Climber climber;
  private final Ledge ledge;
  private final ClimbPath path;

  /* default */ ClimbingUp(final Climber climber, final Ledge ledge) {
    this.climber = climber;
    this.ledge = ledge;
    this.path = new ClimbPath(climber.getPosition(), ledge.standPosition(),
        climber.getSettings().climbUpSeconds());
  }

  @Override
  public ClimbPhase getPhase() {
    return ClimbPhase.CLIMBING_UP;
  }

  @Override
  public ClimbState update(final float tpf) {
    final ClimbState next;
    if (path.isDone()) {
      climber.standFacing(ledge.facing());
      next = NotClimbing.landingAt(climber, ledge.standPosition());
    } else {
      climber.moveTo(path.advance(tpf));
      next = this;
    }
    return next;
  }
}
