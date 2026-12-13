package org.project.r0kshan.settings;

import com.jme3.app.Application;
import com.jme3.system.AppSettings;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Stream;
import org.project.r0kshan.input.ControlAction;
import org.project.r0kshan.input.Controls;
import org.project.r0kshan.menu.MenuButton;
import org.project.r0kshan.menu.MenuChoice;
import org.project.r0kshan.menu.MenuItem;
import org.project.r0kshan.menu.MenuPage;
import org.project.r0kshan.menu.MenuScreen;

/**
 * The settings menu of any game. Audio changes are heard at once; graphics changes wait for Apply,
 * which restarts the window when a display option changed.
 *
 * @param <A> the game's actions
 */
public class SettingsPages<A extends Enum<A> & ControlAction> {
  private static final List<Setting> GRAPHICS = List.of(Setting.RESOLUTION,
      Setting.DISPLAY_MODE, Setting.VSYNC, Setting.FRAME_LIMIT, Setting.ANTI_ALIASING,
      Setting.SHADOWS, Setting.OVERLAY);
  private static final List<Setting> AUDIO = List.of(Setting.MASTER_VOLUME,
      Setting.MUSIC_VOLUME, Setting.EFFECTS_VOLUME);
  private static final String BACK = "Back";
  private static final List<Setting> LOOK = List.of(Setting.MOUSE_SENSITIVITY,
      Setting.STICK_SENSITIVITY, Setting.STICK_DEAD_ZONE, Setting.INVERT_Y);

  private final Application app;
  private final AppSettings settings;
  private final MenuScreen menu;
  private final Consumer<AppSettings> store;
  private final BindingsPage<A> bindingsPage;

  /**
   * Creates the pages, changing these live settings of the app and these controls of the game's
   * actions, and keeping them in the store.
   */
  public SettingsPages(final Application app, final AppSettings settings, final MenuScreen menu,
      final Consumer<AppSettings> store, final Controls<A> controls, final Class<A> actions) {
    this.app = app;
    this.settings = settings;
    this.menu = menu;
    this.store = store;
    this.bindingsPage = new BindingsPage<>(menu, controls, actions,
        code -> app.getInputManager().getKeyName(code), () -> {
          controls.getBindings().save(settings);
          store.accept(settings);
        });
  }

  /** The page choosing between graphics, audio and controls. */
  public MenuPage settingsPage() {
    return new MenuPage("Settings", List.of(
        MenuButton.always("Graphics", () -> menu.open(graphicsPage())),
        MenuButton.always("Audio", () -> menu.open(audioPage())),
        MenuButton.always("Controls", () -> menu.open(controlsPage())),
        MenuButton.always(BACK, menu::back)), menu::back);
  }

  /* default */ MenuPage controlsPage() {
    final Stream<MenuItem> choices = LOOK.stream()
        .map(setting -> choice(setting, settings, () -> store.accept(settings)));
    final Stream<MenuItem> groups = bindingsPage.groups().stream().map(group ->
        MenuButton.always(group + " bindings", () -> menu.open(bindingsPage.page(group))));
    final Stream<MenuItem> rows = Stream.concat(choices, groups);
    return new MenuPage("Controls",
        Stream.concat(rows, Stream.of(MenuButton.always(BACK, menu::back))).toList(), menu::back);
  }

  /* default */ MenuPage graphicsPage() {
    final AppSettings draft = new AppSettings(false);
    draft.copyFrom(settings);
    final Stream<MenuItem> choices = GRAPHICS.stream()
        .map(setting -> choice(setting, draft, () -> {}));
    final Stream<MenuItem> buttons = Stream.of(
        MenuButton.always("Apply", () -> apply(draft)),
        MenuButton.always(BACK, menu::back));
    return new MenuPage("Graphics", Stream.concat(choices, buttons).toList(), menu::back);
  }

  /* default */ MenuPage audioPage() {
    final Stream<MenuItem> choices = AUDIO.stream()
        .map(setting -> choice(setting, settings, () -> store.accept(settings)));
    return new MenuPage("Audio",
        Stream.concat(choices, Stream.of(MenuButton.always(BACK, menu::back))).toList(),
        menu::back);
  }

  private static MenuItem choice(final Setting setting, final AppSettings target,
      final Runnable changed) {
    return new MenuChoice(setting.getLabel(), setting.getChoices(),
        () -> setting.selected(target), index -> {
          setting.select(target, index);
          changed.run();
        });
  }

  /* default */ void apply(final AppSettings draft) {
    final boolean restart = GRAPHICS.stream()
        .anyMatch(setting -> setting.isDisplay()
            && setting.selected(draft) != setting.selected(settings));
    settings.copyFrom(draft);
    store.accept(settings);
    if (restart) {
      // Once started, the app runs on the window's own copy of the settings
      app.setSettings(settings);
      app.restart();
    }
  }
}
