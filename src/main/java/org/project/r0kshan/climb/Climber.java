package org.project.r0kshan.climb;

import com.jme3.bullet.PhysicsSpace;
import com.jme3.bullet.control.BetterCharacterControl;
import com.jme3.math.Quaternion;
import com.jme3.math.Vector3f;
import com.jme3.scene.Spatial;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * The character as the climbing states move it: its controls, its place, the wall it faces, and
 * its physics body, set aside while it climbs.
 */
final class Climber {
  private static final float DROP_CLEARANCE = 0.15f;

  private final Supplier<ClimbInput> input;
  private final ClimbSettings settings;
  private final Vector3f facing = new Vector3f(Vector3f.UNIT_Z);
  private Spatial spatial;
  private BetterCharacterControl body;

  /* default */ Climber(final Supplier<ClimbInput> input, final ClimbSettings settings) {
    this.input = input;
    this.settings = settings;
  }

  /* default */ ClimbSettings getSettings() {
    return settings;
  }

  /* default */ void attach(final Spatial character) {
    spatial = character;
    body = character.getControl(BetterCharacterControl.class);
  }

  /* default */ boolean isInPhysicsSpace() {
    return body != null && body.getPhysicsSpace() != null;
  }

  /* default */ ClimbInput getInput() {
    return input.get();
  }

  /** The ledge ahead of these feet, looking that way, within the character's reach. */
  /* default */ Optional<Ledge> ledgeAhead(final Vector3f feet, final Vector3f view) {
    return LedgeFinder.find(getSpace(), feet, view, settings.grabHeight());
  }

  /* default */ PhysicsSpace getSpace() {
    return body.getPhysicsSpace();
  }

  /* default */ boolean isOnGround() {
    return body.isOnGround();
  }

  /* default */ Vector3f getView() {
    return body.getViewDirection();
  }

  /* default */ Vector3f getPosition() {
    return spatial.getLocalTranslation().clone();
  }

  /* default */ Vector3f getFacing() {
    return facing.clone();
  }

  /* default */ void moveTo(final Vector3f position) {
    spatial.setLocalTranslation(position);
  }

  /** Where the character lands, letting go: a little away from the wall, along outward. */
  /* default */ Vector3f stepBack(final Vector3f from, final Vector3f outward) {
    return from.add(outward.mult(DROP_CLEARANCE));
  }

  /* default */ void face(final Vector3f wall) {
    facing.set(wall);
    turnModel();
  }

  /* default */ void turnToward(final Vector3f wall, final float blend) {
    facing.interpolateLocal(wall, blend).normalizeLocal();
    turnModel();
  }

  /* default */ void standFacing(final Vector3f direction) {
    body.setViewDirection(direction);
  }

  /* default */ void leavePhysics() {
    body.setWalkDirection(Vector3f.ZERO);
    body.setEnabled(false);
  }

  /* default */ void rejoinPhysics() {
    body.setEnabled(true);
    body.getRigidBody().setLinearVelocity(Vector3f.ZERO);
  }

  private void turnModel() {
    spatial.setLocalRotation(new Quaternion().lookAt(facing, Vector3f.UNIT_Y));
  }
}
