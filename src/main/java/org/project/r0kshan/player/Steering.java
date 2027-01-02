package org.project.r0kshan.player;

import com.jme3.bullet.control.BetterCharacterControl;
import com.jme3.math.FastMath;
import com.jme3.math.Quaternion;
import com.jme3.math.Vector3f;
import com.jme3.renderer.Camera;

/** Runs a character relative to the camera and turns it smoothly toward where it runs. */
public final class Steering {
  private static final float TURN_SPEED = 6 * FastMath.PI;

  private Steering() {
  }

  /** Runs the body along the keys seen from the camera, or stops it when no key moves it. */
  public static void run(final BetterCharacterControl body, final Camera view,
      final Vector3f keys, final float speed, final float tpf) {
    if (keys.lengthSquared() == 0) {
      body.setWalkDirection(Vector3f.ZERO);
    } else {
      final Vector3f viewForward = view.getDirection().clone().setY(0).normalizeLocal();
      final Vector3f viewLeft = view.getLeft().clone().setY(0).normalizeLocal();
      final Vector3f walk = viewForward.multLocal(keys.z)
          .addLocal(viewLeft.multLocal(keys.x)).normalizeLocal();
      body.setWalkDirection(walk.mult(speed));
      final boolean movingForwardOnly = keys.z > 0f && Math.abs(keys.x) < 1e-5f;
      if (movingForwardOnly) {
        final Vector3f facing = body.getViewDirection();
        final float yaw = turnToward(FastMath.atan2(facing.x, facing.z),
            FastMath.atan2(walk.x, walk.z), TURN_SPEED * tpf);
        body.setViewDirection(
            new Quaternion().fromAngleAxis(yaw, Vector3f.UNIT_Y).mult(Vector3f.UNIT_Z));
      }
    }
  }

  /* default */ static float turnToward(final float yaw, final float targetYaw,
      final float maxStep) {
    final float delta = FastMath.normalize(targetYaw - yaw, -FastMath.PI, FastMath.PI);
    return yaw + FastMath.clamp(delta, -maxStep, maxStep);
  }
}
