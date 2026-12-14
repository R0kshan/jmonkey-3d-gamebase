package org.project.r0kshan.settings;

import com.jme3.system.AppSettings;
import java.util.prefs.BackingStoreException;
import lombok.extern.log4j.Log4j2;
import org.project.r0kshan.Gamebase;

/** Keeps the player's settings between runs, in the Java preferences of the user. */
@Log4j2
public final class SettingsStore {
  private SettingsStore() {
  }

  /** The defaults, overridden by what the player saved last time. */
  public static AppSettings load() {
    final AppSettings settings = Setting.defaults();
    settings.setTitle(Gamebase.NAME);
    try {
      settings.load(Gamebase.NAME);
    } catch (BackingStoreException e) {
      log.warn("Could not load saved settings, using defaults: {}", e.getMessage());
    }
    return settings;
  }

  /** Keeps these settings for the next time the game starts. */
  public static void save(final AppSettings settings) {
    try {
      settings.save(Gamebase.NAME);
    } catch (BackingStoreException e) {
      log.warn("Could not save the settings: {}", e.getMessage());
    }
  }
}
