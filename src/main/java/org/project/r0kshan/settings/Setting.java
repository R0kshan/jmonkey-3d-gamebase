package org.project.r0kshan.settings;

import com.jme3.system.AppSettings;
import java.util.List;
import java.util.function.ObjIntConsumer;
import java.util.function.ToIntFunction;

/**
 * Every option of the settings menu, as a choice among named values. Display options live in jME's
 * own {@link AppSettings} fields and need the window restarted; the others are stored under their
 * own name and take effect at once.
 */
public enum Setting {
  RESOLUTION("Resolution", DisplayValues.RESOLUTION_NAMES, 0,
      DisplayValues::resolutionIndex, DisplayValues::setResolution),
  DISPLAY_MODE("Display mode", List.of("Windowed", "Fullscreen"), 0,
      settings -> settings.isFullscreen() ? 1 : 0,
      (settings, index) -> settings.setFullscreen(index == 1)),
  VSYNC("V-Sync", DisplayValues.OFF_ON, 1,
      settings -> settings.isVSync() ? 1 : 0, (settings, index) -> settings.setVSync(index == 1)),
  FRAME_LIMIT("Frame rate limit", DisplayValues.FRAME_LIMIT_NAMES, 4,
      DisplayValues::frameLimitIndex,
      (settings, index) -> settings.setFrameRate(DisplayValues.FRAME_LIMITS[index])),
  ANTI_ALIASING("Anti-aliasing", DisplayValues.SAMPLE_NAMES, 2, DisplayValues::samplesIndex,
      (settings, index) -> settings.setSamples(DisplayValues.SAMPLES[index])),
  SHADOWS("Shadows", List.of("Off", "Low", "High"), 2),
  DRAW_DISTANCE("Draw distance", DisplayValues.DISTANCE_NAMES, 1),
  OVERLAY("Performance overlay", List.of("Off", "FPS", "Full stats"), 1),
  MASTER_VOLUME("Master volume", DisplayValues.PERCENTS, 8),
  MUSIC_VOLUME("Music volume", DisplayValues.PERCENTS, 6),
  EFFECTS_VOLUME("Effects volume", DisplayValues.PERCENTS, 10),
  MOUSE_SENSITIVITY("Mouse sensitivity", DisplayValues.SENSITIVITY_NAMES, 3),
  STICK_SENSITIVITY("Gamepad look speed", DisplayValues.SENSITIVITY_NAMES, 3),
  STICK_DEAD_ZONE("Stick dead zone", DisplayValues.DEAD_ZONE_NAMES, 2),
  INVERT_Y("Invert vertical look", DisplayValues.OFF_ON, 0);

  private static final float PERCENT_STEPS = 10f;

  private final String label;
  private final List<String> choices;
  private final int defaultChoice;
  private final boolean display;
  private final ToIntFunction<AppSettings> reader;
  private final ObjIntConsumer<AppSettings> writer;

  Setting(final String label, final List<String> choices, final int defaultChoice,
      final ToIntFunction<AppSettings> reader, final ObjIntConsumer<AppSettings> writer) {
    this.label = label;
    this.choices = choices;
    this.defaultChoice = defaultChoice;
    this.display = true;
    this.reader = reader;
    this.writer = writer;
  }

  Setting(final String label, final List<String> choices, final int defaultChoice) {
    this.label = label;
    this.choices = choices;
    this.defaultChoice = defaultChoice;
    this.display = false;
    this.reader = settings -> settings.getInteger(name());
    this.writer = (settings, index) -> settings.putInteger(name(), index);
  }

  /** Settings with every option at its default: 1280 x 720 windowed, v-sync, 4x anti-aliasing. */
  public static AppSettings defaults() {
    final AppSettings settings = new AppSettings(true);
    for (final Setting setting : values()) {
      setting.select(settings, setting.defaultChoice);
    }
    return settings;
  }

  /** The name shown in the menu. */
  public String getLabel() {
    return label;
  }

  /** The names of the values to choose from. */
  public List<String> getChoices() {
    return List.copyOf(choices);
  }

  /** Whether changing it restarts the window. */
  public boolean isDisplay() {
    return display;
  }

  /** The index of the current value among {@link #getChoices()}. */
  public int selected(final AppSettings settings) {
    return Math.clamp(reader.applyAsInt(settings), 0, choices.size() - 1);
  }

  /** Picks the value at this index of {@link #getChoices()}. */
  public void select(final AppSettings settings, final int index) {
    writer.accept(settings, Math.clamp(index, 0, choices.size() - 1));
  }

  /** The factor of a sensitivity setting: 1 is the default feel. */
  public float factor(final AppSettings settings) {
    return DisplayValues.SENSITIVITIES[selected(settings)];
  }

  /** How far a stick moves before it counts, from 0 to 1, for the dead zone setting. */
  public float deadZone(final AppSettings settings) {
    return DisplayValues.DEAD_ZONES[selected(settings)];
  }

  /** Whether an Off / On setting is on. */
  public boolean isOn(final AppSettings settings) {
    return selected(settings) == 1;
  }

  /** The value of a percentage setting, from 0 to 1. */
  public float fraction(final AppSettings settings) {
    return selected(settings) / PERCENT_STEPS;
  }

  /** How far the land is drawn, in meters, for the draw distance setting. */
  public float meters(final AppSettings settings) {
    return DisplayValues.DISTANCES[selected(settings)];
  }
}
