package org.project.r0kshan;

import com.jme3.app.SimpleApplication;
import com.jme3.app.state.AppStateManager;
import com.jme3.system.AppSettings;
import java.io.IOException;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Set;
import java.util.function.Function;
import lombok.extern.log4j.Log4j2;
import org.project.r0kshan.audio.Music;
import org.project.r0kshan.audio.SoundState;
import org.project.r0kshan.interactables.InteractableLayout;
import org.project.r0kshan.menu.MenuButton;
import org.project.r0kshan.menu.MenuCommand;
import org.project.r0kshan.menu.MenuPage;
import org.project.r0kshan.menu.MenuScreen;
import org.project.r0kshan.save.SaveGame;
import org.project.r0kshan.save.SaveSlot;
import org.project.r0kshan.save.SaveSlotMenu;
import org.project.r0kshan.save.SaveSlots;
import org.project.r0kshan.settings.SettingsPages;
import org.project.r0kshan.settings.SettingsStore;

/**
 * Moves between the main menu, the game and the pause menu: Escape pauses the game, and goes back
 * a page in the menus. A game saves into its own slot: the one it was loaded from, or a new one
 * the first time it is saved.
 */
@Log4j2
public final class GameFlow {
  private static final Map<GameAction, MenuCommand> MENU_COMMANDS = Map.of(
      GameAction.MENU_UP, MenuCommand.ABOVE, GameAction.MENU_DOWN, MenuCommand.BELOW,
      GameAction.MENU_LEFT, MenuCommand.PREVIOUS, GameAction.MENU_RIGHT, MenuCommand.NEXT,
      GameAction.MENU_CONFIRM, MenuCommand.CONFIRM, GameAction.MENU_CLICK, MenuCommand.CLICK,
      GameAction.MENU_CLICK_BACK, MenuCommand.CLICK_BACK);

  private final SimpleApplication app;
  private final GameControls controls;
  private final AppSettings settings;
  private final SaveSlots<SaveGame> saves;
  private final MenuScreen menu;
  private final SettingsPages settingsPages;
  private final SaveSlotMenu<SaveGame> loadMenu;
  private OptionalInt slot = OptionalInt.empty();
  private boolean savedSincePause;

  /** Creates the flow; {@link #start()} shows the main menu. */
  public GameFlow(final SimpleApplication app, final AppSettings settings,
      final SaveSlots<SaveGame> saves, final MenuScreen menu, final GameControls controls) {
    this.app = app;
    this.controls = controls;
    this.settings = settings;
    this.saves = saves;
    this.menu = menu;
    this.settingsPages =
        new SettingsPages(app, settings, menu, SettingsStore::save, controls);
    final Set<Integer> collectibles =
        InteractableLayout.collectibleIndices(InteractableLayout.testArea());
    // Counts only real collectibles, as loading the game does
    final Function<SaveGame, String> progress = game -> game.collected().stream()
        .filter(collectibles::contains).count() + " / " + collectibles.size() + " collected";
    this.loadMenu = new SaveSlotMenu<>(menu, saves, progress, ZoneId.systemDefault(),
        saved -> play(GameSession.fromSave(settings, saved.game()),
            OptionalInt.of(saved.number())),
        this::mainPage);
  }

  /** Wires the menus to the controls, so Escape pauses instead of quitting; shows the main menu. */
  public void start() {
    app.getInputManager().deleteMapping(SimpleApplication.INPUT_MAPPING_EXIT);
    controls.onPress(GameAction.PAUSE, this::escape);
    controls.onPress(GameAction.MENU_BACK, () -> {
      if (menu.isEnabled()) {
        menu.back();
      }
    });
    MENU_COMMANDS.forEach((action, command) -> controls.onPress(action,
        () -> menu.navigate(command)));
    menu.show(mainPage());
  }

  /** What Escape does: back a page in the menus, or pause the game. */
  public void escape() {
    if (menu.isEnabled()) {
      menu.back();
    } else if (session() != null) {
      pause();
    }
  }

  private GameSession session() {
    return app.getStateManager().getState(GameSession.class);
  }

  /* default */ MenuPage mainPage() {
    return new MenuPage("GAMEBASE", List.of(
        MenuButton.always("Start new game",
            () -> play(GameSession.newGame(settings), OptionalInt.empty())),
        MenuButton.when("Load game", () -> !saves.isEmpty(),
            () -> menu.open(loadMenu.listPage())),
        MenuButton.always("Settings", () -> menu.open(settingsPages.settingsPage())),
        MenuButton.always("Quit game", app::stop)), () -> {});
  }

  /* default */ MenuPage pausePage() {
    return new MenuPage("Paused", List.of(
        MenuButton.always("Resume", this::resume),
        new MenuButton(() -> savedSincePause ? "Game saved" : "Save game", () -> "",
            () -> true, this::save),
        MenuButton.always("Settings", () -> menu.open(settingsPages.settingsPage())),
        MenuButton.always("Main menu", this::mainMenu),
        MenuButton.always("Quit game", app::stop)), this::resume);
  }

  private void play(final GameSession game, final OptionalInt fromSlot) {
    slot = fromSlot;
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
      final SaveGame game = session().snapshot();
      final SaveSlot<SaveGame> saved = slot.isPresent()
          ? saves.save(slot.getAsInt(), game) : saves.saveNew(game);
      slot = OptionalInt.of(saved.number());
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
