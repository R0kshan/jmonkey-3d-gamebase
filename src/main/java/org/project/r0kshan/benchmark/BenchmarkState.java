package org.project.r0kshan.benchmark;

import com.jme3.app.Application;
import com.jme3.input.event.KeyInputEvent;
import com.jme3.system.AppSettings;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import lombok.extern.log4j.Log4j2;
import org.project.r0kshan.GameAction;
import org.project.r0kshan.GameControls;
import org.project.r0kshan.GameSession;
import org.project.r0kshan.audio.Music;
import org.project.r0kshan.audio.SoundState;
import org.project.r0kshan.input.Binding;
import org.project.r0kshan.state.GameAppState;

/**
 * A benchmark run: a new game starts, the movement keys are pressed by the state itself in a
 * square loop around the start, and the frame times it measures become a {@link BenchmarkReport}
 * that it logs before the app stops.
 */
@Log4j2
public class BenchmarkState extends GameAppState {
  private static final double SETTLE_SECONDS = 1.0;
  private static final double LEG_SECONDS = 2.0;
  private static final List<GameAction> SQUARE = List.of(GameAction.FORWARD, GameAction.RIGHT,
      GameAction.BACKWARD, GameAction.LEFT);

  private final AppSettings settings;
  private final double seconds;
  private final List<Double> frameTimes = new ArrayList<>();
  private Phase phase = Phase.SETTLING;
  private double elapsed;
  private int leg = -1;
  private long lastFrameNanos = System.nanoTime();
  private GameControls controls;
  private BenchmarkReport result;

  private enum Phase {
    SETTLING, RUNNING, DONE
  }

  /** Runs a new game for this many seconds, then logs what it measured. */
  public BenchmarkState(final AppSettings settings, final double seconds) {
    super();
    this.settings = settings;
    this.seconds = seconds;
  }

  @Override
  protected void initialize(final Application app) {
    controls = getState(GameControls.class, true);
    getStateManager().attach(GameSession.newGame(settings));
    SoundState.playMusic(getStateManager(), Music.GAME);
  }

  @Override
  protected void cleanup(final Application app) {
    // The run ends with the app
  }

  @Override
  protected void onEnable() {
    // The run is not pausable
  }

  @Override
  protected void onDisable() {
    // The run is not pausable
  }

  @Override
  public void update(final float tpf) {
    final long now = System.nanoTime();
    final double frameMillis = (now - lastFrameNanos) / 1_000_000.0;
    lastFrameNanos = now;
    elapsed += tpf;
    switch (phase) {
      case SETTLING -> {
        if (elapsed >= SETTLE_SECONDS) {
          phase = Phase.RUNNING;
          elapsed = 0;
          leg = 0;
          setKey(keyOf(GameAction.SPRINT), true);
          setKey(keyOf(SQUARE.get(0)), true);
          log.info("Benchmark: running for {} seconds", seconds);
        }
      }
      case RUNNING -> runFrame(frameMillis);
      case DONE -> {
        // The report is logged and the app is stopping
      }
    }
  }

  private void runFrame(final double frameMillis) {
    frameTimes.add(frameMillis);
    final int wantedLeg = (int) (elapsed / LEG_SECONDS) % SQUARE.size();
    if (wantedLeg != leg) {
      setKey(keyOf(SQUARE.get(leg)), false);
      setKey(keyOf(SQUARE.get(wantedLeg)), true);
      leg = wantedLeg;
    }
    if (elapsed >= seconds) {
      finish();
    }
  }

  private void finish() {
    phase = Phase.DONE;
    result = BenchmarkReport.from(frameTimes);
    log.info(String.format(Locale.ROOT,
        "Benchmark: %d frames in %.1f seconds, %.1f average FPS, "
            + "%.1f minimum FPS, %.1f 1%% low FPS",
        result.frames(), result.seconds(), result.averageFps(), result.minimumFps(),
        result.onePercentLowFps()));
    getApplication().stop();
  }

  private int keyOf(final GameAction action) {
    return Stream.concat(controls.getBindings().getBindings(action).stream(),
            action.getDefaults().stream())
        .filter(Binding.Key.class::isInstance).map(Binding.Key.class::cast)
        .map(Binding.Key::keyCode)
        .findFirst()
        .orElseThrow(() -> new IllegalStateException(
            action + " is bound to no key, so the benchmark cannot press it"));
  }

  private void setKey(final int keyCode, final boolean pressed) {
    controls.getRawInput().onKeyEvent(new KeyInputEvent(keyCode, ' ', pressed, false));
  }

  /* default */ BenchmarkReport report() {
    return result;
  }

  /* default */ int framesMeasured() {
    return frameTimes.size();
  }
}