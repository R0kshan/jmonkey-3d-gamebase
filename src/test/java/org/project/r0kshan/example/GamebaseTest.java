package org.project.r0kshan.example;

import com.jme3.app.StatsAppState;
import com.jme3.system.AppSettings;
import junit.framework.TestCase;
import org.project.r0kshan.Headless;
import org.project.r0kshan.menu.MenuScreen;
import org.project.r0kshan.settings.Setting;

/** The game starts on its menu, and the performance overlay follows its setting. */
public class GamebaseTest extends TestCase {
  private static final int OFF = 0;
  private static final int FPS = 1;
  private static final int FULL_STATS = 2;

  private final AppSettings settings = Setting.defaults();
  private Headless<Gamebase> game;

  @Override
  protected void setUp() {
    game = Headless.launch(new Gamebase(settings), new AppSettings(true));
    game.frames(2);
  }

  @Override
  protected void tearDown() {
    game.close();
  }

  private String overlayWith(final int choice) {
    game.run(() -> Setting.OVERLAY.select(settings, choice));
    game.frames(2);
    return game.call(() -> {
      final StatsAppState stats = game.app().getStateManager().getState(StatsAppState.class);
      return stats.getFpsText().getCullHint() + " " + stats.getStatsView().getCullHint();
    });
  }

  public void testGameOpensOnTheMenu() {
    assertTrue(game.call(() -> game.app().getStateManager().getState(MenuScreen.class)
        .isEnabled()));
  }

  public void testOverlayOffHidesEverything() {
    assertEquals("Always Always", overlayWith(OFF));
  }

  public void testOverlayFpsShowsOnlyTheFrameRate() {
    overlayWith(OFF);
    assertEquals("Never Always", overlayWith(FPS));
  }

  public void testOverlayFullStatsShowsBoth() {
    assertEquals("Never Never", overlayWith(FULL_STATS));
  }
}
