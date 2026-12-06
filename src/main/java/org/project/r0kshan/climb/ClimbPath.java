package org.project.r0kshan.climb;

import com.jme3.math.FastMath;
import com.jme3.math.Vector3f;

/**
 * The feet's path during a climb up: rising first, then moving over the edge, so the body never
 * cuts through the ledge. It lasts as long as the climb-up animation.
 */
public final class ClimbPath {

  /** Progress at the end of the climb. */
  public static final float DONE = 1f;
  // Length of the climb-up animation: the move and the clip end together
  private static final float DURATION = 1f;
  // The body rises during the first 60% of the climb and moves over the edge from 45%
  private static final float RISE_END = 0.6f;
  private static final float ADVANCE_START = 0.45f;

  private final Vector3f start;
  private final Vector3f end;
  private float progress;

  /**
   * Starts a climb.
   *
   * @param start the feet now
   * @param end the feet standing on top
   */
  public ClimbPath(final Vector3f start, final Vector3f end) {
    this.start = start.clone();
    this.end = end.clone();
  }

  /**
   * Moves the climb on by some time.
   *
   * @param seconds time since the last step
   * @return where the feet are now: a new vector
   */
  public Vector3f advance(final float seconds) {
    progress = Math.min(DONE, progress + seconds / DURATION);
    return position(start, end, progress);
  }

  /**
   * Whether the feet have reached the top.
   *
   * @return true once the whole climb has played
   */
  public boolean isDone() {
    return progress >= DONE;
  }

  /**
   * The feet's position part-way through a climb.
   *
   * @param start the feet when the climb started
   * @param end the feet standing on top
   * @param progress how far through the climb, 0 to {@link #DONE}
   * @return a new vector
   */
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
