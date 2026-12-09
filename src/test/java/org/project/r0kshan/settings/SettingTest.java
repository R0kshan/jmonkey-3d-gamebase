package org.project.r0kshan.settings;

import com.jme3.system.AppSettings;
import junit.framework.TestCase;

public class SettingTest extends TestCase {
  private final AppSettings settings = Setting.defaults();

  public void testDefaultWindowIs720pWindowedWithVsync() {
    assertEquals("1280x720 window false vsync true", settings.getWidth() + "x"
        + settings.getHeight() + " window " + settings.isFullscreen() + " vsync "
        + settings.isVSync());
  }

  public void testDefaultWindowSizeMatchesTheResolution() {
    assertEquals(settings.getWidth(), settings.getWindowWidth());
  }

  public void testDefaultAntiAliasingIs4x() {
    assertEquals(4, settings.getSamples());
  }

  public void testEverySettingReadsBackWhatWasSelected() {
    for (final Setting setting : Setting.values()) {
      final int last = setting.getChoices().size() - 1;
      setting.select(settings, last);
      assertEquals(setting.name(), last, setting.selected(settings));
    }
  }

  public void testResolutionSetsTheWindowSizeToo() {
    Setting.RESOLUTION.select(settings, 2);
    assertEquals(1920, settings.getWindowWidth());
  }

  public void testSelectionsOutOfRangeAreClamped() {
    Setting.SHADOWS.select(settings, 99);
    assertEquals(2, Setting.SHADOWS.selected(settings));
  }

  public void testUnlistedResolutionShowsTheClosestOne() {
    settings.setResolution(1366, 768);
    assertEquals(0, Setting.RESOLUTION.selected(settings));
  }

  public void testNoFrameLimitIsUnlimited() {
    settings.setFrameRate(-1);
    assertEquals("Unlimited", Setting.FRAME_LIMIT.getChoices()
        .get(Setting.FRAME_LIMIT.selected(settings)));
  }

  public void testVolumeIsAFraction() {
    Setting.MUSIC_VOLUME.select(settings, 3);
    assertEquals(0.3f, Setting.MUSIC_VOLUME.fraction(settings), 1e-6f);
  }

  public void testOnlyWindowOptionsNeedARestart() {
    assertTrue(Setting.ANTI_ALIASING.isDisplay() && !Setting.SHADOWS.isDisplay());
  }

  public void testClosestPrefersTheFirstOnATie() {
    assertEquals(0, DisplayValues.closest(new int[] {10, 20}, 15));
  }
}
