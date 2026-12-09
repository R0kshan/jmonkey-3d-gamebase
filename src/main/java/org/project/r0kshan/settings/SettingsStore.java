package org.project.r0kshan.settings;

import com.jme3.system.AppSettings;
import java.util.prefs.BackingStoreException;
import lombok.extern.log4j.Log4j2;

/** Keeps the player's settings between runs, in the Java preferences of the user. */
@Log4j2
public final class SettingsStore {
  private static final String KEY = "Gamebase";

  private SettingsStore() {
  }

  /** The defaults, overridden by what the player saved last time. */
  public static AppSettings load() {
    final AppSettings settings = Setting.defaults();
    settings.setTitle(KEY);
    try {
      settings.load(KEY);
    } catch (BackingStoreException e) {
      log.warn("Could not load saved settings, using defaults: {}", e.getMessage());
    }
    return settings;
  }

  /** Keeps these settings for the next time the game starts. */
  public static void save(final AppSettings settings) {
    try {
      settings.save(KEY);
    } catch (BackingStoreException e) {
      log.warn("Could not save the settings: {}", e.getMessage());
    }
  }
}
