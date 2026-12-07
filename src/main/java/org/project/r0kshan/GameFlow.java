package org.project.r0kshan;

import com.jme3.app.SimpleApplication;
import com.jme3.app.state.AppStateManager;
import com.jme3.input.InputManager;
import com.jme3.input.KeyInput;
import com.jme3.input.controls.ActionListener;
import com.jme3.input.controls.KeyTrigger;
import com.jme3.system.AppSettings;
import java.io.IOException;
import java.util.List;
import lombok.extern.log4j.Log4j2;
import org.project.r0kshan.audio.Music;
import org.project.r0kshan.audio.SoundState;
import org.project.r0kshan.menu.MenuButton;
import org.project.r0kshan.menu.MenuPage;
import org.project.r0kshan.menu.MenuScreen;
import org.project.r0kshan.save.SaveStore;
import org.project.r0kshan.settings.SettingsPages;
import org.project.r0kshan.settings.SettingsStore;

/**
 * Moves between the main menu, the game and the pause menu: Escape pauses the game, and goes back
 * a page in the menus.
 */
@Log4j2
public class GameFlow implements ActionListener {
  private static final String ESCAPE = "Escape";

  private final SimpleApplication app;
  private final AppSettings settings;
  private final SaveStore saves;
  private final MenuScreen menu;
  private final SettingsPages settingsPages;
  private boolean savedSincePause;

  /** Creates the flow; {@link #start()} shows the main menu. */
  public GameFlow(final SimpleApplication app, final AppSettings settings, final SaveStore saves,
      final MenuScreen menu) {
    this.app = app;
    this.settings = settings;
    this.saves = saves;
    this.menu = menu;
    this.settingsPages = new SettingsPages(app, settings, menu, SettingsStore::save);
  }

  /** Takes over the Escape key and shows the main menu. */
  public void start() {
    final InputManager input = app.getInputManager();
    input.deleteMapping(SimpleApplication.INPUT_MAPPING_EXIT);
    input.addMapping(ESCAPE, new KeyTrigger(KeyInput.KEY_ESCAPE));
    input.addListener(this, ESCAPE);
    menu.show(mainPage());
  }

  @Override
  public void onAction(final String name, final boolean isPressed, final float tpf) {
    if (isPressed && menu.isEnabled()) {
      menu.back();
    } else if (isPressed && session() != null) {
      pause();
    }
  }

  private GameSession session() {
    return app.getStateManager().getState(GameSession.class);
  }

  /* default */ MenuPage mainPage() {
    return new MenuPage("GAMEBASE", List.of(
        MenuButton.always("Start new game", () -> play(GameSession.newGame(settings))),
        MenuButton.when("Load game", () -> saves.load().isPresent(),
            () -> saves.load().ifPresent(save -> play(GameSession.fromSave(settings, save)))),
        MenuButton.always("Settings", () -> menu.open(settingsPages.settingsPage())),
        MenuButton.always("Quit game", app::stop)), () -> {});
  }

  /* default */ MenuPage pausePage() {
    return new MenuPage("Paused", List.of(
        MenuButton.always("Resume", this::resume),
        new MenuButton(() -> savedSincePause ? "Game saved" : "Save game", () -> true,
            this::save),
        MenuButton.always("Settings", () -> menu.open(settingsPages.settingsPage())),
        MenuButton.always("Main menu", this::mainMenu),
        MenuButton.always("Quit game", app::stop)), this::resume);
  }

  private void play(final GameSession game) {
    menu.setEnabled(false);
    app.getStateManager().attach(game);
    SoundState.playMusic(app.getStateManager(), Music.GAME);
  }

  private void pause() {
    session().setEnabled(false);
    savedSincePause = false;
    menu.show(pausePage());
  }

  private void resume() {
    menu.setEnabled(false);
    session().setEnabled(true);
  }

  private void save() {
    try {
      saves.save(session().snapshot());
      savedSincePause = true;
    } catch (IOException e) {
      log.error("Could not save the game: {}", e.getMessage());
    }
  }

  private void mainMenu() {
    final AppStateManager states = app.getStateManager();
    states.detach(session());
    SoundState.playMusic(states, Music.MENU);
    menu.show(mainPage());
  }
}
