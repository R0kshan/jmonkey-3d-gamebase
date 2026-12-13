package org.project.r0kshan.settings;

import com.jme3.app.SimpleApplication;
import com.jme3.input.KeyInput;
import com.jme3.input.event.KeyInputEvent;
import com.jme3.system.AppSettings;
import java.util.concurrent.atomic.AtomicInteger;
import junit.framework.TestCase;
import org.project.r0kshan.input.ControlBindings;
import org.project.r0kshan.input.Controls;
import org.project.r0kshan.input.Gamepads;
import org.project.r0kshan.input.TestAction;
import org.project.r0kshan.menu.MenuItem;
import org.project.r0kshan.menu.MenuPage;
import org.project.r0kshan.menu.MenuScreen;

/** Each setting, changed in the menu, reaches the game: display ones by restarting the window. */
public class SettingsPagesTest extends TestCase {
  private final AppSettings settings = Setting.defaults();
  private final AtomicInteger saves = new AtomicInteger();
  private final RecordingApp app = new RecordingApp();
  private final Controls<TestAction> controls = new Controls<>(
      new ControlBindings<>(TestAction.class), TestAction.class, Gamepads.NONE);
  private final MenuScreen menu = new MenuScreen();
  private final SettingsPages<TestAction> pages = new SettingsPages<>(app, settings, menu,
      changed -> saves.incrementAndGet(), controls, TestAction.class);

  /** Records what the settings menu asks of the app instead of opening a window. */
  private static final class RecordingApp extends SimpleApplication {
    private AppSettings applied;
    private int restarts;

    @Override
    public void simpleInitApp() {
      // Never started
    }

    @Override
    public void setSettings(final AppSettings settings) {
      super.setSettings(settings);
      applied = settings;
    }

    @Override
    public void restart() {
      restarts++;
    }
  }

  private static MenuItem row(final MenuPage page, final String label) {
    return page.items().stream().filter(item -> item.label().equals(label)).findFirst()
        .orElseThrow();
  }

  private void applyAfterClicking(final String label, final int clicks) {
    final MenuPage graphics = pages.graphicsPage();
    for (int click = 0; click < clicks; click++) {
      row(graphics, label).press(true);
    }
    row(graphics, "Apply").press(true);
  }

  public void testResolutionResizesTheWindow() {
    applyAfterClicking("Resolution", 1);
    assertEquals("1600x900 window 1600x900 restarts 1", app.applied.getWidth() + "x"
        + app.applied.getHeight() + " window " + app.applied.getWindowWidth() + "x"
        + app.applied.getWindowHeight() + " restarts " + app.restarts);
  }

  public void testDisplayModeGoesFullscreen() {
    applyAfterClicking("Display mode", 1);
    assertEquals("true 1", app.applied.isFullscreen() + " " + app.restarts);
  }

  public void testVsyncTurnsOff() {
    applyAfterClicking("V-Sync", 1);
    assertEquals("false 1", app.applied.isVSync() + " " + app.restarts);
  }

  public void testFrameRateLimitCapsTheFrameRate() {
    applyAfterClicking("Frame rate limit", 1);
    assertEquals("30 1", app.applied.getFrameRate() + " " + app.restarts);
  }

  public void testUnlimitedFrameRateRemovesTheCap() {
    settings.setFrameRate(60);
    applyAfterClicking("Frame rate limit", 3);
    assertEquals(-1, app.applied.getFrameRate());
  }

  public void testAntiAliasingSetsTheSamples() {
    applyAfterClicking("Anti-aliasing", 1);
    assertEquals("8 1", app.applied.getSamples() + " " + app.restarts);
  }

  public void testShadowsChangeWithoutRestarting() {
    applyAfterClicking("Shadows", 1);
    assertEquals("0 restarts 0", Setting.SHADOWS.selected(settings) + " restarts "
        + app.restarts);
  }

  public void testOverlayChangesWithoutRestarting() {
    applyAfterClicking("Performance overlay", 1);
    assertEquals("2 restarts 0", Setting.OVERLAY.selected(settings) + " restarts "
        + app.restarts);
  }

  public void testApplyWithoutChangesDoesNotRestart() {
    applyAfterClicking("Apply", 0);
    assertEquals(0, app.restarts);
  }

  public void testApplySavesTheSettings() {
    applyAfterClicking("Shadows", 1);
    assertEquals(1, saves.get());
  }

  public void testGraphicsChangesWaitForApply() {
    row(pages.graphicsPage(), "Shadows").press(true);
    assertEquals(2, Setting.SHADOWS.selected(settings));
  }

  public void testLeavingWithoutApplyKeepsTheOldSettings() {
    final MenuPage graphics = pages.graphicsPage();
    row(graphics, "Resolution").press(true);
    row(graphics, "Back").press(true);
    assertEquals("1280 0", settings.getWidth() + " " + app.restarts);
  }

  public void testAudioChangesAreHeardAndSavedAtOnce() {
    row(pages.audioPage(), "Music volume").press(false);
    assertEquals("5 1", Setting.MUSIC_VOLUME.selected(settings) + " " + saves.get());
  }

  public void testEveryVolumeIsOnTheAudioPage() {
    assertEquals("Master volume, Music volume, Effects volume, Back", String.join(", ",
        pages.audioPage().items().stream().map(MenuItem::label).toList()));
  }

  public void testSettingsOfferGraphicsAudioAndControls() {
    assertEquals("Graphics, Audio, Controls, Back", String.join(", ",
        pages.settingsPage().items().stream().map(MenuItem::label).toList()));
  }

  public void testControlsPageOffersLookSettingsAndBindingsPerGroup() {
    assertEquals("Mouse sensitivity, Gamepad look speed, Stick dead zone, Invert vertical look, "
        + "Play bindings, Menu bindings, Back",
        String.join(", ", pages.controlsPage().items().stream().map(MenuItem::label).toList()));
  }

  public void testDeadZoneStartsAtFifteenPercentAndStepsUp() {
    final float before = Setting.STICK_DEAD_ZONE.deadZone(settings);
    row(pages.controlsPage(), "Stick dead zone").press(true);
    assertEquals("0.15 0.2 1", before + " " + Setting.STICK_DEAD_ZONE.deadZone(settings) + " "
        + saves.get());
  }

  public void testEachGroupListsItsRebindableActions() {
    row(pages.controlsPage(), "Play bindings").press(true);
    final String play = String.join(", ",
        menu.getPage().items().stream().map(MenuItem::label).toList());
    row(pages.controlsPage(), "Menu bindings").press(true);
    assertEquals("Jump, Fire, Walk, Reset to defaults, Back | Choose, Reset to defaults, Back",
        play + " | " + String.join(", ",
        menu.getPage().items().stream().map(MenuItem::label).toList()));
  }

  public void testLookSettingsChangeAndAreKeptAtOnce() {
    row(pages.controlsPage(), "Invert vertical look").press(true);
    assertEquals("true 1", Setting.INVERT_Y.isOn(settings) + " " + saves.get());
  }

  public void testMouseSensitivityStepsUp() {
    row(pages.controlsPage(), "Mouse sensitivity").press(true);
    assertEquals(1.25f, Setting.MOUSE_SENSITIVITY.factor(settings), 1e-6f);
  }

  public void testRebindingFromTheMenuIsSavedInTheSettings() {
    row(pages.controlsPage(), "Play bindings").press(true);
    row(menu.getPage(), "Jump").press(true);
    controls.getRawInput().onKeyEvent(new KeyInputEvent(KeyInput.KEY_J, 'j', true, false));
    controls.update(0f);
    assertEquals("key:" + KeyInput.KEY_J + ",pad:SOUTH 1",
        settings.getString("Control.JUMP") + " " + saves.get());
  }

  public void testGraphicsListsEveryGraphicsOptionThenApplyAndBack() {
    assertEquals(9, pages.graphicsPage().items().size());
  }
}
