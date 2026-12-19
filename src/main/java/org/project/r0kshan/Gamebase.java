package org.project.r0kshan;

import com.jme3.app.DebugKeysAppState;
import com.jme3.app.DetailedProfilerState;
import com.jme3.app.SimpleApplication;
import com.jme3.app.StatsAppState;
import com.jme3.asset.plugins.ClasspathLocator;
import com.jme3.audio.AudioListenerState;
import com.jme3.system.AppSettings;
import com.jme3.system.JmeContext;
import java.util.OptionalDouble;
import org.lwjgl.system.Configuration;
import org.project.r0kshan.audio.SoundState;
import org.project.r0kshan.benchmark.BenchmarkState;
import org.project.r0kshan.input.ControlBindings;
import org.project.r0kshan.input.Gamepads;
import org.project.r0kshan.input.GlfwGamepads;
import org.project.r0kshan.menu.MenuScreen;
import org.project.r0kshan.save.SaveGameFormat;
import org.project.r0kshan.save.SaveSlots;
import org.project.r0kshan.settings.Setting;
import org.project.r0kshan.settings.SettingsStore;

/** A minimal world with physics, a climbing character and interactables, behind a main menu. */
public class Gamebase extends SimpleApplication {
  /** The game's name: its window title, and where its settings and saves are kept. */
  public static final String NAME = "Gamebase";
  private static final String ASSETS_ROOT = "assets";
  private static final String ASYNC_GLFW = "glfw_async";
  private static final String BENCHMARK = "gamebase.benchmark";
  private static final String BENCHMARK_SECONDS = "gamebase.benchmark.seconds";
  private static final double DEFAULT_SECONDS = 30;
  private static final int FULL_STATS = 2;

  private final AppSettings liveSettings;
  private int shownOverlay = -1;

  /** Creates the game with the stats overlay, audio and debug keys, using these settings. */
  public Gamebase(final AppSettings settings) {
    super(new StatsAppState(), new AudioListenerState(), new DebugKeysAppState());
    this.liveSettings = settings;
  }

  /** Starts the game, with the settings the player last chose. */
  public static void main(final String[] args) {
    if (System.getProperty("os.name").startsWith("Mac")) {
      Configuration.GLFW_LIBRARY_NAME.set(ASYNC_GLFW);
    }
    final AppSettings settings = SettingsStore.load();
    final Gamebase app = new Gamebase(settings);
    app.setSettings(settings);
    app.setShowSettings(false);
    app.start();
  }

  @Override
  public void simpleInitApp() {
    assetManager.registerLocator(ASSETS_ROOT, ClasspathLocator.class);
    final ControlBindings<GameAction> bindings = new ControlBindings<>(GameAction.class);
    bindings.load(liveSettings);
    final boolean windowed = getContext().getType() == JmeContext.Type.Display;
    final GameControls controls =
        new GameControls(bindings, windowed ? new GlfwGamepads() : Gamepads.NONE);
    controls.setDeadZone(() -> Setting.STICK_DEAD_ZONE.deadZone(liveSettings));
    final MenuScreen menu = new MenuScreen();
    stateManager.attachAll(controls, new SoundState(liveSettings), disabledProfiler());
    final OptionalDouble benchmark = benchmarkSeconds();
    if (benchmark.isPresent()) {
      stateManager.attach(new BenchmarkState(liveSettings, benchmark.getAsDouble()));
      return;
    }
    stateManager.attach(menu);
    new GameFlow(this, liveSettings, SaveSlots.inUserStorage(NAME, new SaveGameFormat()), menu,
        controls).start();
  }

  /** The length in seconds of the benchmark run, when the benchmark property asks for one. */
  private static OptionalDouble benchmarkSeconds() {
    return Boolean.parseBoolean(System.getProperty(BENCHMARK))
        ? OptionalDouble.of(Double.parseDouble(System.getProperty(BENCHMARK_SECONDS,
            String.valueOf(DEFAULT_SECONDS))))
        : OptionalDouble.empty();
  }

  @Override
  public void simpleUpdate(final float tpf) {
    final int overlay = Setting.OVERLAY.selected(liveSettings);
    if (overlay != shownOverlay) {
      final StatsAppState stats = stateManager.getState(StatsAppState.class);
      stats.setDisplayFps(overlay > 0);
      stats.setDisplayStatView(overlay == FULL_STATS);
      shownOverlay = overlay;
    }
  }

  private static DetailedProfilerState disabledProfiler() {
    final DetailedProfilerState profiler = new DetailedProfilerState();
    profiler.setEnabled(false);
    return profiler;
  }
}
