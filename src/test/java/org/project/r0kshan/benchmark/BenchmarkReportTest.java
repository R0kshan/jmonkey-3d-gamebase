package org.project.r0kshan.benchmark;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Frame times of a benchmark run turned into the numbers a player feels. */
public class BenchmarkReportTest {
  private static final double DELTA = 1e-6;

  @Test
  public void testAverageAndMinimum() {
    final BenchmarkReport report = BenchmarkReport.from(List.of(10.0, 20.0));
    assertEquals(2, report.frames());
    assertEquals(0.03, report.seconds(), DELTA);
    assertEquals(2.0 / 0.03, report.averageFps(), DELTA);
    assertEquals(50.0, report.minimumFps(), DELTA);
  }

  @Test
  public void testOnePercentLowCountsTheWorstHundredthOfFrames() {
    final List<Double> frameTimes = new ArrayList<>();
    for (int index = 0; index < 198; index++) {
      frameTimes.add(10.0);
    }
    frameTimes.add(20.0);
    frameTimes.add(50.0);
    final BenchmarkReport report = BenchmarkReport.from(frameTimes);
    assertEquals(200, report.frames());
    assertEquals(2.05, report.seconds(), DELTA);
    assertEquals(200.0 / 2.05, report.averageFps(), DELTA);
    assertEquals(20.0, report.minimumFps(), DELTA);
    assertEquals(2000.0 / 70.0, report.onePercentLowFps(), DELTA);
  }

  @Test
  public void testNoFramesMeasuredIsAnError() {
    assertThrows(IllegalArgumentException.class, () -> BenchmarkReport.from(List.of()));
  }
}