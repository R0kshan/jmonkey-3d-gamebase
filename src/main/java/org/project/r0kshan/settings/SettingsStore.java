package org.project.r0kshan.settings;

import com.jme3.system.AppSettings;
import java.util.prefs.BackingStoreException;
import lombok.extern.log4j.Log4j2;

/** Keeps a game's settings between runs, under its name, in the Java preferences of the user. */
@Log4j2
public final class SettingsStore {
  private final String gameName;

  /** Creates the store of this game, whose name also titles its window. */
  public SettingsStore(final String gameName) {
    this.gameName = gameName;
  }

  /** The defaults, overridden by what the player saved last time. */
  public AppSettings load() {
    final AppSettings settings = Setting.defaults();
    settings.setTitle(gameName);
    try {
      settings.load(gameName);
    } catch (BackingStoreException e) {
      log.warn("Could not load saved settings, using defaults: {}", e.getMessage());
    }
    return settings;
  }

  /** Keeps these settings for the next time the game starts. */
  public void save(final AppSettings settings) {
    try {
      settings.save(gameName);
    } catch (BackingStoreException e) {
      log.warn("Could not save the settings: {}", e.getMessage());
    }
  }
}
