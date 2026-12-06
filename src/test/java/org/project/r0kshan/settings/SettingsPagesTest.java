package org.project.r0kshan.settings;

import com.jme3.app.SimpleApplication;
import com.jme3.system.AppSettings;
import java.util.concurrent.atomic.AtomicInteger;
import junit.framework.TestCase;
import org.project.r0kshan.menu.MenuItem;
import org.project.r0kshan.menu.MenuPage;
import org.project.r0kshan.menu.MenuScreen;

public class SettingsPagesTest extends TestCase {
  private final AppSettings settings = Setting.defaults();
  private final AtomicInteger saves = new AtomicInteger();
  private final SettingsPages pages = new SettingsPages(new SimpleApplication() {
    @Override
    public void simpleInitApp() {
      // Never started
    }
  }, settings, new MenuScreen(), changed -> saves.incrementAndGet());

  private static MenuItem row(final MenuPage page, final String label) {
    return page.items().stream().filter(item -> item.label().equals(label)).findFirst()
        .orElseThrow();
  }

  public void testGraphicsChangesWaitForApply() {
    final MenuPage graphics = pages.graphicsPage();
    row(graphics, "Shadows").press(true);
    assertEquals(2, Setting.SHADOWS.selected(settings));
  }

  public void testApplyKeepsTheChanges() {
    final MenuPage graphics = pages.graphicsPage();
    row(graphics, "Shadows").press(true);
    row(graphics, "Apply").press(true);
    assertEquals("shadows off, saved once", "0 1",
        Setting.SHADOWS.selected(settings) + " " + saves.get());
  }

  public void testAudioChangesAreHeardAndSavedAtOnce() {
    row(pages.audioPage(), "Music volume").press(false);
    assertEquals("5 1", Setting.MUSIC_VOLUME.selected(settings) + " " + saves.get());
  }

  public void testGraphicsListsEveryGraphicsOptionThenApplyAndBack() {
    assertEquals(9, pages.graphicsPage().items().size());
  }
}
