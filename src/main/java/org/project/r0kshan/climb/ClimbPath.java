package org.project.r0kshan.climb;

import com.jme3.math.FastMath;
import com.jme3.math.Vector3f;

/**
 * The feet's path during a climb up: rising first, then moving over the edge, so the body never
 * cuts through the ledge.
 */
public final class ClimbPath {
  public static final float DONE = 1f;
  private static final float RISE_END = 0.6f;
  private static final float ADVANCE_START = 0.45f;

  private final Vector3f start;
  private final Vector3f end;
  private final float seconds;
  private float progress;

  /** Starts a climb that takes this many seconds. */
  public ClimbPath(final Vector3f start, final Vector3f end, final float seconds) {
    this.start = start.clone();
    this.end = end.clone();
    this.seconds = seconds;
  }

  /** Moves the climb on by some time. */
  public Vector3f advance(final float elapsed) {
    progress = Math.min(DONE, progress + elapsed / seconds);
    return position(start, end, progress);
  }

  /** Whether the feet have reached the top. */
  public boolean isDone() {
    return progress >= DONE;
  }

  /** The feet's position part-way through a climb. */
  public static Vector3f position(final Vector3f start, final Vector3f end,
      final float progress) {
    final float rise = smoothStep(progress / RISE_END);
    final float advance = smoothStep((progress - ADVANCE_START) / (DONE - ADVANCE_START));
    return new Vector3f(FastMath.interpolateLinear(advance, start.x, end.x),
        FastMath.interpolateLinear(rise, start.y, end.y),
        FastMath.interpolateLinear(advance, start.z, end.z));
  }

  /* default */ static float smoothStep(final float value) {
    final float clamped = FastMath.clamp(value, 0f, DONE);
    return clamped * clamped * (3 - 2 * clamped);
  }
}
