package org.project.r0kshan.settings;

import com.jme3.app.Application;
import com.jme3.system.AppSettings;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Stream;
import org.project.r0kshan.menu.MenuButton;
import org.project.r0kshan.menu.MenuChoice;
import org.project.r0kshan.menu.MenuItem;
import org.project.r0kshan.menu.MenuPage;
import org.project.r0kshan.menu.MenuScreen;

/**
 * The settings menu. Audio changes are heard at once; graphics changes wait for Apply, which
 * restarts the window when a display option changed.
 */
public class SettingsPages {
  private static final List<Setting> GRAPHICS = List.of(Setting.RESOLUTION,
      Setting.DISPLAY_MODE, Setting.VSYNC, Setting.FRAME_LIMIT, Setting.ANTI_ALIASING,
      Setting.SHADOWS, Setting.OVERLAY);
  private static final List<Setting> AUDIO = List.of(Setting.MASTER_VOLUME,
      Setting.MUSIC_VOLUME, Setting.EFFECTS_VOLUME);

  private final Application app;
  private final AppSettings settings;
  private final MenuScreen menu;
  private final Consumer<AppSettings> store;

  /** Creates the pages, changing these live settings of the app and keeping them in the store. */
  public SettingsPages(final Application app, final AppSettings settings, final MenuScreen menu,
      final Consumer<AppSettings> store) {
    this.app = app;
    this.settings = settings;
    this.menu = menu;
    this.store = store;
  }

  /** The page choosing between graphics and audio. */
  public MenuPage settingsPage() {
    return new MenuPage("Settings", List.of(
        MenuButton.always("Graphics", () -> menu.open(graphicsPage())),
        MenuButton.always("Audio", () -> menu.open(audioPage())),
        MenuButton.always("Back", menu::back)), menu::back);
  }

  /* default */ MenuPage graphicsPage() {
    final AppSettings draft = new AppSettings(false);
    draft.copyFrom(settings);
    final Stream<MenuItem> choices = GRAPHICS.stream()
        .map(setting -> choice(setting, draft, () -> {}));
    final Stream<MenuItem> buttons = Stream.of(
        MenuButton.always("Apply", () -> apply(draft)),
        MenuButton.always("Back", menu::back));
    return new MenuPage("Graphics", Stream.concat(choices, buttons).toList(), menu::back);
  }

  /* default */ MenuPage audioPage() {
    final Stream<MenuItem> choices = AUDIO.stream()
        .map(setting -> choice(setting, settings, () -> store.accept(settings)));
    return new MenuPage("Audio",
        Stream.concat(choices, Stream.of(MenuButton.always("Back", menu::back))).toList(),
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
