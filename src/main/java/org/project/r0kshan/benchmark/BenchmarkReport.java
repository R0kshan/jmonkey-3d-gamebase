package org.project.r0kshan.benchmark;

import java.util.Comparator;
import java.util.List;

/**
 * What one benchmark run measured, computed from its frame times: the numbers a player feels,
 * in frames per second.
 */
public record BenchmarkReport(int frames, double seconds, double averageFps, double minimumFps,
    double onePercentLowFps) {

  private static final double MILLIS_PER_SECOND = 1000.0;
  private static final double ONE_PERCENT = 0.01;

  /**
   * Computes the report from one frame time in milliseconds per measured frame, in the order
   * they happened; throws {@link IllegalArgumentException} when no frame was measured.
   */
  public static BenchmarkReport from(final List<Double> frameTimesMillis) {
    if (frameTimesMillis.isEmpty()) {
      throw new IllegalArgumentException("no frames were measured");
    }
    final double totalMillis = frameTimesMillis.stream().mapToDouble(Double::doubleValue).sum();
    final double seconds = totalMillis / MILLIS_PER_SECOND;
    return new BenchmarkReport(frameTimesMillis.size(), seconds,
        frameTimesMillis.size() / seconds, MILLIS_PER_SECOND / slowest(frameTimesMillis),
        lowOnePercent(frameTimesMillis.size(), frameTimesMillis));
  }

  private static double slowest(final List<Double> frameTimesMillis) {
    return frameTimesMillis.stream().mapToDouble(Double::doubleValue).max().orElseThrow();
  }

  /** The frames per second of the worst hundredth of frames: the stutters a player feels. */
  private static double lowOnePercent(final int frames, final List<Double> frameTimesMillis) {
    final int worstFrames = Math.max(1, (int) Math.ceil(frames * ONE_PERCENT));
    final double worstMillis = frameTimesMillis.stream().sorted(Comparator.reverseOrder())
        .limit(worstFrames).mapToDouble(Double::doubleValue).sum();
    return MILLIS_PER_SECOND * worstFrames / worstMillis;
  }
}