package org.project.r0kshan;

import com.jme3.app.Application;
import com.jme3.app.SimpleApplication;
import com.jme3.app.state.BaseAppState;
import com.jme3.asset.plugins.ClasspathLocator;
import com.jme3.audio.Listener;
import com.jme3.system.AppSettings;
import com.jme3.system.JmeContext;
import com.jme3.system.NativeLibraryLoader;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.project.r0kshan.input.ControlBindings;
import org.project.r0kshan.input.Gamepads;

/**
 * Runs an app without a window or sound card, for tests that need real app states. Work is
 * handed to the app's own thread and waited for, one frame at a time.
 */
public final class Headless<T extends SimpleApplication> {
  private static final long TIMEOUT_SECONDS = 30;
  private static final int FRAME_RATE = 120;

  private final T app;
  private final Object frameLock = new Object();
  private long updates;

  private Headless(final T app) {
    this.app = app;
  }

  /** Starts this app headless, with these settings, and waits until it is initialized. */
  public static <T extends SimpleApplication> Headless<T> launch(final T app,
      final AppSettings settings) {
    NativeLibraryLoader.loadNativeLibrary("bulletjme", true);
    settings.setFrameRate(FRAME_RATE);
    app.setSettings(settings);
    app.setShowSettings(false);
    app.setPauseOnLostFocus(false);
    app.start(JmeContext.Type.Headless, true);
    final Headless<T> headless = new Headless<>(app);
    headless.run(() -> app.getStateManager().attach(new BaseAppState() {
      @Override
      protected void initialize(final Application application) {
        // Only counts frames
      }

      @Override
      protected void cleanup(final Application application) {
        // Only counts frames
      }

      @Override
      protected void onEnable() {
        // Only counts frames
      }

      @Override
      protected void onDisable() {
        // Only counts frames
      }

      @Override
      public void update(final float tpf) {
        headless.countFrame();
      }
    }));
    return headless;
  }

  /** Starts an empty app that loads the game's assets. */
  public static Headless<EmptyApp> launch() {
    return launch(new EmptyApp(), new AppSettings(true));
  }

  /** The running app; only touch it from {@link #call} or {@link #run}. */
  public T app() {
    return app;
  }

  /** Runs this on the app's thread during the next frame and returns its result, never null. */
  public <R> R call(final Callable<R> work) {
    try {
      return app.enqueue(work).get(TIMEOUT_SECONDS, TimeUnit.SECONDS);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new IllegalStateException(e);
    } catch (ExecutionException | TimeoutException e) {
      throw new IllegalStateException(e);
    }
  }

  /** Runs this on the app's thread during the next frame. */
  public void run(final Runnable work) {
    // jME reports a null result as a timeout
    call(() -> {
      work.run();
      return Boolean.TRUE;
    });
  }

  private void countFrame() {
    synchronized (frameLock) {
      updates++;
      frameLock.notifyAll();
    }
  }

  /** Waits for this many whole frames to go by. */
  public void frames(final int count) {
    final long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(TIMEOUT_SECONDS);
    synchronized (frameLock) {
      final long target = updates + count + 1;
      while (updates < target) {
        final long left = TimeUnit.NANOSECONDS.toMillis(deadline - System.nanoTime());
        if (left <= 0) {
          throw new IllegalStateException("The app stopped updating");
        }
        try {
          frameLock.wait(left);
        } catch (InterruptedException e) {
          Thread.currentThread().interrupt();
          throw new IllegalStateException(e);
        }
      }
    }
  }

  /**
   * Stops the app and waits until it has stopped. If its thread died of an uncaught exception
   * it never reports that it stopped, so the wait gives up instead of hanging the build.
   */
  public void close() {
    try {
      CompletableFuture.runAsync(() -> app.stop(true)).get(TIMEOUT_SECONDS, TimeUnit.SECONDS);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new IllegalStateException(e);
    } catch (ExecutionException | TimeoutException e) {
      throw new IllegalStateException("The app did not stop; look for an uncaught exception", e);
    }
  }

  /** An app with nothing in it but the game's assets, its controls and a sound listener. */
  public static class EmptyApp extends SimpleApplication {
    private final GameControls controls =
        new GameControls(new ControlBindings<>(GameAction.class), Gamepads.NONE);

    @Override
    public void simpleInitApp() {
      assetManager.registerLocator("assets", ClasspathLocator.class);
      // Headless apps have no listener; this one lets tests see the master volume
      listener = new Listener();
      stateManager.attach(controls);
    }

    /** The game's controls, with no gamepads. */
    public GameControls controls() {
      return controls;
    }
  }
}
