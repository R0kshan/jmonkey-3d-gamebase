package org.project.r0kshan;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.jme3.system.AppSettings;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.project.r0kshan.menu.MenuScreen;
import org.project.r0kshan.settings.Setting;

/** The benchmark system property: the game starts a run instead of the menu. */
public class BenchmarkModeTest {
  private static final String BENCHMARK = "gamebase.benchmark";
  private static final String BENCHMARK_SECONDS = "gamebase.benchmark.seconds";

  private Headless<Gamebase> game;

  @BeforeEach
  protected void setUp() {
    System.setProperty(BENCHMARK, "true");
    System.setProperty(BENCHMARK_SECONDS, "0.2");
    game = Headless.launch(new Gamebase(Setting.defaults()), new AppSettings(true));
  }

  @AfterEach
  protected void tearDown() {
    System.clearProperty(BENCHMARK);
    System.clearProperty(BENCHMARK_SECONDS);
    game.close();
  }

  @Test
  public void testTheRunStartsAGameWithoutTheMenu() {
    game.frames(2);
    // jME reports a null result as a timeout, so presence is checked as a boolean
    assertTrue(game.call(() -> game.app().getStateManager().getState(GameSession.class) != null));
    assertFalse(game.call(() -> game.app().getStateManager().getState(MenuScreen.class) != null));
  }
}