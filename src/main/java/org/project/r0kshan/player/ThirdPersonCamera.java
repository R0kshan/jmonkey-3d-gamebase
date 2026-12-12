package org.project.r0kshan.player;

import com.jme3.input.ChaseCamera;
import com.jme3.input.InputManager;
import com.jme3.math.FastMath;
import com.jme3.math.Vector3f;
import com.jme3.renderer.Camera;
import com.jme3.scene.Spatial;

/**
 * Action-game camera: the mouse always turns it around the character, and tilts it only while
 * the player asks to; a gamepad's look stick turns and tilts it at any time.
 */
public final class ThirdPersonCamera extends ChaseCamera {
  private static final float TURN_FACTOR = 5f;
  private static final float TILT_FACTOR = 0.5f;
  private static final float DEFAULT_TILT = 0.2f;
  private static final float MAX_TILT = 60f * FastMath.DEG_TO_RAD;
  private static final float FOLLOW_DISTANCE = 6f;
  private static final Vector3f LOOK_AT_OFFSET = new Vector3f(0, 1f, 0);
  private static final float STICK_TURN_SPEED = 2.5f;
  private static final float STICK_TILT_SPEED = 1.5f;

  private final LookInput look;

  private ThirdPersonCamera(final Camera camera, final Spatial target, final InputManager input,
      final LookInput look) {
    super(camera, target, input);
    this.look = look;
  }

  /** Puts the camera behind a character facing +Z and keeps it there at a fixed distance. */
  public static ThirdPersonCamera follow(final Camera camera, final Spatial target,
      final InputManager input, final LookInput look) {
    final ThirdPersonCamera chase = new ThirdPersonCamera(camera, target, input, look);
    chase.setSmoothMotion(false);
    chase.setDefaultHorizontalRotation(behindAngle(Vector3f.UNIT_Z));
    chase.setDefaultVerticalRotation(DEFAULT_TILT);
    chase.setMaxVerticalRotation(MAX_TILT);
    chase.setDefaultDistance(FOLLOW_DISTANCE);
    chase.setLookAtOffset(LOOK_AT_OFFSET);
    chase.setDragToRotate(false);
    chase.setTrailingEnabled(false);
    return chase;
  }

  @Override
  public void update(final float tpf) {
    super.rotateCamera(look.stickTurn() * STICK_TURN_SPEED * tpf);
    super.vRotateCamera(vertical(look.stickTilt()) * STICK_TILT_SPEED * tpf);
    super.update(tpf);
  }

  @Override
  protected void rotateCamera(final float value) {
    super.rotateCamera(value * TURN_FACTOR * look.mouseScale());
  }

  @Override
  protected void vRotateCamera(final float value) {
    if (look.isTilting()) {
      super.vRotateCamera(vertical(value) * TILT_FACTOR * look.mouseScale());
    }
  }

  private float vertical(final float value) {
    return look.isInvertedY() ? -value : value;
  }

  /* default */ static float behindAngle(final Vector3f forward) {
    return FastMath.atan2(-forward.z, -forward.x);
  }
}
