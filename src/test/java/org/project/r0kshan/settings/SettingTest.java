package org.project.r0kshan.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.jme3.system.AppSettings;
import org.junit.jupiter.api.Test;

public class SettingTest {
  private final AppSettings settings = Setting.defaults();

  @Test
  public void testDefaultWindowIs720pWindowedWithVsync() {
    assertEquals("1280x720 window false vsync true", settings.getWidth() + "x"
        + settings.getHeight() + " window " + settings.isFullscreen() + " vsync "
        + settings.isVSync());
  }

  @Test
  public void testDefaultWindowSizeMatchesTheResolution() {
    assertEquals(settings.getWidth(), settings.getWindowWidth());
  }

  @Test
  public void testDefaultAntiAliasingIs4x() {
    assertEquals(4, settings.getSamples());
  }

  @Test
  public void testEverySettingReadsBackWhatWasSelected() {
    for (final Setting setting : Setting.values()) {
      final int last = setting.getChoices().size() - 1;
      setting.select(settings, last);
      assertEquals(last, setting.selected(settings), setting.name());
    }
  }

  @Test
  public void testResolutionSetsTheWindowSizeToo() {
    Setting.RESOLUTION.select(settings, 2);
    assertEquals(1920, settings.getWindowWidth());
  }

  @Test
  public void testSelectionsOutOfRangeAreClamped() {
    Setting.SHADOWS.select(settings, 99);
    assertEquals(2, Setting.SHADOWS.selected(settings));
  }

  @Test
  public void testUnlistedResolutionShowsTheClosestOne() {
    settings.setResolution(1366, 768);
    assertEquals(0, Setting.RESOLUTION.selected(settings));
  }

  @Test
  public void testNoFrameLimitIsUnlimited() {
    settings.setFrameRate(-1);
    assertEquals("Unlimited", Setting.FRAME_LIMIT.getChoices()
        .get(Setting.FRAME_LIMIT.selected(settings)));
  }

  @Test
  public void testVolumeIsAFraction() {
    Setting.MUSIC_VOLUME.select(settings, 3);
    assertEquals(0.3f, Setting.MUSIC_VOLUME.fraction(settings), 1e-6f);
  }

  @Test
  public void testDrawDistanceIsInMeters() {
    assertEquals(300f, Setting.DRAW_DISTANCE.meters(settings), 1e-6f);
    Setting.DRAW_DISTANCE.select(settings, 3);
    assertEquals(Float.POSITIVE_INFINITY, Setting.DRAW_DISTANCE.meters(settings), 1e-6f);
  }

  @Test
  public void testOnlyWindowOptionsNeedARestart() {
    assertTrue(Setting.ANTI_ALIASING.isDisplay() && !Setting.SHADOWS.isDisplay());
  }

  @Test
  public void testClosestPrefersTheFirstOnATie() {
    assertEquals(0, DisplayValues.closest(new int[] {10, 20}, 15));
  }
}
