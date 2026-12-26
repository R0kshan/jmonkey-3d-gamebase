package org.project.r0kshan.settings;

import com.jme3.system.AppSettings;
import java.util.List;
import java.util.stream.IntStream;

/** The display modes the settings menu offers, and how they map onto {@link AppSettings}. */
final class DisplayValues {
  /* default */ static final int[][] RESOLUTIONS = {
      {1280, 720}, {1600, 900}, {1920, 1080}, {2560, 1440},
  };
  /* default */ static final List<String> RESOLUTION_NAMES = IntStream.range(0, RESOLUTIONS.length)
      .mapToObj(index -> RESOLUTIONS[index][0] + " x " + RESOLUTIONS[index][1]).toList();
  /* default */ static final int UNLIMITED = -1;
  /* default */ static final int[] FRAME_LIMITS = {30, 60, 120, 144, UNLIMITED};
  /* default */ static final List<String> FRAME_LIMIT_NAMES =
      List.of("30", "60", "120", "144", "Unlimited");
  /* default */ static final int[] SAMPLES = {0, 2, 4, 8};
  /* default */ static final List<String> SAMPLE_NAMES = List.of("Off", "2x", "4x", "8x");
  /* default */ static final List<String> OFF_ON = List.of("Off", "On");
  /* default */ static final float[] SENSITIVITIES = {0.25f, 0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f, 3f};
  /* default */ static final List<String> SENSITIVITY_NAMES = IntStream
      .range(0, SENSITIVITIES.length)
      .mapToObj(index -> Math.round(SENSITIVITIES[index] * 100) + "%").toList();
  /* default */ static final float[] DEAD_ZONES = {0.05f, 0.1f, 0.15f, 0.2f, 0.25f, 0.3f};
  /* default */ static final List<String> DEAD_ZONE_NAMES = IntStream
      .range(0, DEAD_ZONES.length)
      .mapToObj(index -> Math.round(DEAD_ZONES[index] * 100) + "%").toList();
  /* default */ static final List<String> PERCENTS =
      IntStream.rangeClosed(0, 10).mapToObj(step -> step * 10 + "%").toList();
  /* default */ static final float[] DISTANCES = {150f, 300f, 600f,
      Float.POSITIVE_INFINITY};
  /* default */ static final List<String> DISTANCE_NAMES =
      List.of("150 m", "300 m", "600 m", "Unlimited");

  private DisplayValues() {
  }

  /* default */ static int resolutionIndex(final AppSettings settings) {
    final int[] pixels = IntStream.range(0, RESOLUTIONS.length)
        .map(index -> RESOLUTIONS[index][0] * RESOLUTIONS[index][1]).toArray();
    return closest(pixels, settings.getWidth() * settings.getHeight());
  }

  /**
   * Sets the resolution, and the window size too, which jME uses instead once the window has one.
   */
  /* default */ static void setResolution(final AppSettings settings, final int index) {
    settings.setResolution(RESOLUTIONS[index][0], RESOLUTIONS[index][1]);
    settings.setWindowSize(RESOLUTIONS[index][0], RESOLUTIONS[index][1]);
  }

  /* default */ static int frameLimitIndex(final AppSettings settings) {
    final int limit = settings.getFrameRate();
    return limit > 0 ? closest(FRAME_LIMITS, limit) : FRAME_LIMITS.length - 1;
  }

  /* default */ static int samplesIndex(final AppSettings settings) {
    return closest(SAMPLES, Math.max(0, settings.getSamples()));
  }

  /** The index of the value nearest to the target; the first one on a tie. */
  /* default */ static int closest(final int[] values, final int target) {
    int best = 0;
    for (int index = 1; index < values.length; index++) {
      if (Math.abs(values[index] - target) < Math.abs(values[best] - target)) {
        best = index;
      }
    }
    return best;
  }
}
