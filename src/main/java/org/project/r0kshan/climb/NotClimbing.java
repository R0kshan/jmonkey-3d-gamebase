package org.project.r0kshan.climb;

import com.jme3.bullet.PhysicsSpace;
import com.jme3.math.Vector3f;
import java.util.Optional;

/**
 * On the ground or in the air, under physics: running at a ledge grabs it or climbs onto it, and
 * running at a climbing wall holds on to it. Not right after letting go, or it would grab again.
 */
final class NotClimbing implements ClimbState {
  private static final float AIR_GRAB_DROP = 0.5f;

  private final Climber climber;
  private float regrabDelay;

  private NotClimbing(final Climber climber, final float regrabDelay) {
    this.climber = climber;
    this.regrabDelay = regrabDelay;
  }

  /* default */ static NotClimbing ready(final Climber climber) {
    return new NotClimbing(climber, 0f);
  }

  /* default */ static NotClimbing landingAt(final Climber climber, final Vector3f position) {
    climber.moveTo(position);
    return new NotClimbing(climber, climber.getSettings().regrabDelay());
  }

  @Override
  public ClimbPhase getPhase() {
    return ClimbPhase.NONE;
  }

  @Override
  public void enter() {
    climber.rejoinPhysics();
  }

  @Override
  public void exit() {
    climber.leavePhysics();
  }

  @Override
  public ClimbState update(final float tpf) {
    regrabDelay = Math.max(0f, regrabDelay - tpf);
    return regrabDelay <= 0 && climber.getInput().moving() ? grab() : this;
  }

  private ClimbState grab() {
    final Vector3f feet = climber.getPosition();
    final PhysicsSpace space = climber.getSpace();
    final Vector3f view = climber.getView();
    final Optional<Ledge> ahead = climber.ledgeAhead(feet, view);
    final ClimbSettings settings = climber.getSettings();
    final LedgeReach reach = ahead.map(found -> settings.reachFor(found.top() - feet.y))
        .orElse(LedgeReach.NONE);
    final ClimbState next;
    if (reach == LedgeReach.GRAB) {
      final float lowest = climber.isOnGround() ? feet.y : feet.y - AIR_GRAB_DROP;
      next = Hanging.grab(climber, ahead.get(), lowest);
    } else if (reach == LedgeReach.CLIMB_ONTO && LedgeFinder.hasRoomOnTop(space, ahead.get())) {
      climber.face(ahead.get().facing());
      next = new ClimbingUp(climber, ahead.get());
    } else {
      next = WallFinder.find(space, feet, view)
          .<ClimbState>map(spot -> OnWall.holdAt(climber, spot)).orElse(this);
    }
    return next;
  }
}
