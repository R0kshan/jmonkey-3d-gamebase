package org.project.r0kshan.benchmark;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.jme3.math.Vector3f;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.project.r0kshan.GameSession;
import org.project.r0kshan.Headless;
import org.project.r0kshan.settings.Setting;

/** A benchmark run in a real app: it starts a game, presses the movement keys and measures. */
public class BenchmarkStateTest {
  private static final double RUN_SECONDS = 60;
  private static final int FRAMES = 200;

  private Headless<Headless.EmptyApp> game;
  private BenchmarkState benchmark;

  @BeforeEach
  protected void setUp() {
    game = Headless.launch();
    benchmark = new BenchmarkState(Setting.defaults(), RUN_SECONDS);
    game.run(() -> game.app().getStateManager().attach(benchmark));
  }

  @AfterEach
  protected void tearDown() {
    game.close();
  }

  @Test
  public void testTheRunStartsAGameAndMovesTheCharacter() {
    game.frames(FRAMES);
    final Vector3f feet = game.call(() -> game.app().getStateManager()
        .getState(GameSession.class).snapshot().feet());
    assertTrue(feet.lengthSquared() > 0.25, "The character stayed near the start: " + feet);
  }

  @Test
  public void testFrameTimesAreMeasuredWhileRunning() {
    game.frames(FRAMES);
    assertTrue(game.call(benchmark::framesMeasured) > 0);
    // jME reports a null result as a timeout, so the absent report is checked as a boolean
    assertTrue(game.call(() -> benchmark.report() == null));
  }
}