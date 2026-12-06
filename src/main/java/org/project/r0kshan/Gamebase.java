package org.project.r0kshan;

import com.jme3.app.DebugKeysAppState;
import com.jme3.app.DetailedProfilerState;
import com.jme3.app.SimpleApplication;
import com.jme3.app.StatsAppState;
import com.jme3.asset.plugins.ClasspathLocator;
import com.jme3.audio.AudioListenerState;
import com.jme3.bullet.BulletAppState;
import com.jme3.system.AppSettings;
import java.util.prefs.BackingStoreException;
import lombok.extern.log4j.Log4j2;
import org.lwjgl.system.Configuration;
import org.project.r0kshan.interactables.InteractableLayout;
import org.project.r0kshan.interactables.InteractablesState;
import org.project.r0kshan.player.PlayerState;

/** A minimal world with physics, a climbing character and interactables to test them. */
@Log4j2
public class Gamebase extends SimpleApplication {
  private static final String TITLE = "Gamebase";
  private static final String ASSETS_ROOT = "assets";
  private static final String ASYNC_GLFW = "glfw_async";
  private static final String FIRST_THREAD_VAR = "JAVA_STARTED_ON_FIRST_THREAD_";

  /** Creates the game with the stats overlay, audio and debug keys. */
  public Gamebase() {
    super(new StatsAppState(), new AudioListenerState(), new DebugKeysAppState());
  }

  /** Starts the game, with the settings the player last chose. */
  public static void main(final String[] args) {
    final boolean onFirstThread = isOnMacFirstThread();
    if (isMac() && !onFirstThread) {
      Configuration.GLFW_LIBRARY_NAME.set(ASYNC_GLFW);
    }
    final Gamebase app = new Gamebase();
    app.setSettings(savedSettings());
    if (onFirstThread) {
      log.warn("Settings dialog skipped: it hangs under -XstartOnFirstThread, which is not "
          + "needed on macOS any more");
      app.setShowSettings(false);
    }
    app.start();
  }

  private static boolean isMac() {
    return System.getProperty("os.name").startsWith("Mac");
  }

  private static boolean isOnMacFirstThread() {
    return isMac()
        && System.getenv(FIRST_THREAD_VAR + ProcessHandle.current().pid()) != null;
  }

  // AppSettings extends HashMap, but jME's API requires that exact type
  @SuppressWarnings("PMD.LooseCoupling")
  private static AppSettings savedSettings() {
    final AppSettings settings = new AppSettings(true);
    settings.setTitle(TITLE);
    try {
      settings.load(TITLE);
    } catch (BackingStoreException e) {
      log.warn("Could not load saved settings, using defaults: {}", e.getMessage());
    }
    return settings;
  }

  @Override
  public void simpleInitApp() {
    assetManager.registerLocator(ASSETS_ROOT, ClasspathLocator.class);
    final PlayerState player = new PlayerState();
    stateManager.attachAll(new BulletAppState(), new PhysicsWorldState(), new SceneState(),
        player,
        new InteractablesState(InteractableLayout.testArea(), player::getFeet,
            player::playPickUp),
        disabledProfiler());
  }

  private static DetailedProfilerState disabledProfiler() {
    final DetailedProfilerState profiler = new DetailedProfilerState();
    profiler.setEnabled(false);
    return profiler;
  }
}
