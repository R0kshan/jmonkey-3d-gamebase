package org.project.r0kshan.player;

import com.jme3.input.ChaseCamera;
import com.jme3.input.InputManager;
import com.jme3.math.FastMath;
import com.jme3.math.Vector3f;
import com.jme3.renderer.Camera;
import com.jme3.scene.Spatial;
import java.util.function.BooleanSupplier;

/**
 * Action-game camera: the mouse always turns it around the character, and tilts it only while
 * the player asks to.
 */
public final class ThirdPersonCamera extends ChaseCamera {
  private static final float TURN_FACTOR = 5f;
  private static final float TILT_FACTOR = 0.5f;
  private static final float DEFAULT_TILT = 0.2f;
  private static final float MAX_TILT = 60f * FastMath.DEG_TO_RAD;
  private static final float FOLLOW_DISTANCE = 6f;
  private static final Vector3f LOOK_AT_OFFSET = new Vector3f(0, 1f, 0);

  private final BooleanSupplier tilting;

  private ThirdPersonCamera(final Camera camera, final Spatial target, final InputManager input,
      final BooleanSupplier tilting) {
    super(camera, target, input);
    this.tilting = tilting;
  }

  /** Puts the camera behind a character facing +Z and keeps it there at a fixed distance. */
  public static ThirdPersonCamera follow(final Camera camera, final Spatial target,
      final InputManager input, final BooleanSupplier tilting) {
    final ThirdPersonCamera chase = new ThirdPersonCamera(camera, target, input, tilting);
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
  protected void rotateCamera(final float value) {
    super.rotateCamera(value * TURN_FACTOR);
  }

  @Override
  protected void vRotateCamera(final float value) {
    if (tilting.getAsBoolean()) {
      super.vRotateCamera(value * TILT_FACTOR);
    }
  }

  /* default */ static float behindAngle(final Vector3f forward) {
    return FastMath.atan2(-forward.z, -forward.x);
  }
}
