package org.project.r0kshan.player;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.jme3.math.FastMath;
import com.jme3.math.Vector3f;
import org.junit.jupiter.api.Test;

public class ThirdPersonCameraTest {
  private static final float EPSILON = 1e-4f;

  private static Vector3f cameraOffset(final float angle) {
    return new Vector3f(FastMath.cos(angle), 0, FastMath.sin(angle));
  }

  @Test
  public void testCameraEndsUpOppositeTheFacing() {
    final Vector3f[] facings = {
        Vector3f.UNIT_Z, Vector3f.UNIT_X, new Vector3f(-1, 0, -1).normalizeLocal(),
    };
    for (final Vector3f forward : facings) {
      final Vector3f offset = cameraOffset(ThirdPersonCamera.behindAngle(forward));
      assertTrue(offset.add(forward).length() < EPSILON, "camera behind " + forward);
    }
  }
}
