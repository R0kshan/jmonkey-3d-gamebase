package org.project.r0kshan.example;

import com.jme3.system.AppSettings;
import org.project.r0kshan.Headless;
import org.project.r0kshan.input.ControlBindings;
import org.project.r0kshan.input.Gamepads;

/** An empty app with the example's controls, without gamepads, to play the example in tests. */
public class ExampleApp extends Headless.EmptyApp {
  private final GameControls controls =
      new GameControls(new ControlBindings<>(GameAction.class), Gamepads.NONE);

  /** Starts an example app headless, and waits until it is initialized. */
  public static Headless<ExampleApp> launch() {
    return Headless.launch(new ExampleApp(), new AppSettings(true));
  }

  @Override
  public void simpleInitApp() {
    super.simpleInitApp();
    stateManager.attach(controls);
  }

  /** The example's controls. */
  public GameControls controls() {
    return controls;
  }
}
